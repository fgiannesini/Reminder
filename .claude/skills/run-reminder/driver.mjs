#!/usr/bin/env node
// Drives the real Reminder app: throwaway PostgreSQL (Docker) + built jar + headless Edge/Chrome over CDP.
// Reads one command per line on stdin (heredoc or interactive). No npm dependencies (Node >= 22).
import {execFileSync, spawn} from 'node:child_process';
import {closeSync, existsSync, mkdirSync, mkdtempSync, openSync, readFileSync, rmSync, writeFileSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join, resolve} from 'node:path';
import {createInterface} from 'node:readline';
import {setTimeout as sleep} from 'node:timers/promises';
import {fileURLToPath} from 'node:url';

const ROOT = resolve(fileURLToPath(import.meta.url), '../../../..');
const APP_PORT = Number(process.env.RUN_APP_PORT ?? 18080);
const DB_PORT = Number(process.env.RUN_DB_PORT ?? 55432);
const DB_NAME = 'reminder-run-db';
const BASE = `http://localhost:${APP_PORT}`;
const OUT = resolve(process.env.RUN_OUT ?? join(ROOT, 'build/run-reminder'));
const JAR = join(ROOT, 'build/libs/Reminder-1.0.jar');
const BROWSER = process.env.RUN_BROWSER ?? [
    'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
    'C:/Program Files/Google/Chrome/Application/chrome.exe',
    '/usr/bin/chromium', '/usr/bin/google-chrome',
].find(existsSync);

const cleanups = [];
const consoleLines = [];

const docker = (...args) => execFileSync('docker', args, {encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe']});

const waitFor = async (what, probe, timeoutMs = 60_000) => {
    const end = Date.now() + timeoutMs;
    let last;
    while (Date.now() < end) {
        try {
            const result = await probe();
            if (result) return result;
        } catch (error) {
            last = error;
        }
        await sleep(250);
    }
    throw new Error(`timeout waiting for ${what}${last ? `: ${last.message}` : ''}`);
};

const portIsFree = async (port) => {
    try {
        await fetch(`http://localhost:${port}`, {signal: AbortSignal.timeout(1000)});
        return false;
    } catch (error) {
        return error.cause?.code === 'ECONNREFUSED';
    }
};

const startDatabase = async () => {
    try {
        docker('info');
    } catch {
        throw new Error('Docker daemon unreachable: run `rdctl start`, then wait until `docker info` succeeds');
    }
    // Fails if the container already exists, so a second driver never destroys a running one
    docker('run', '-d', '--rm', '--name', DB_NAME, '-e', 'POSTGRES_PASSWORD=run', '-p', `127.0.0.1:${DB_PORT}:5432`, 'postgres');
    cleanups.push(() => docker('rm', '-f', DB_NAME));
    // -h 127.0.0.1: the image's temporary init server only listens on the socket
    await waitFor('PostgreSQL', () => docker('exec', DB_NAME, 'pg_isready', '-h', '127.0.0.1', '-U', 'postgres'));
};

const startApp = async () => {
    if (!existsSync(JAR)) throw new Error(`${JAR} missing: run ./gradlew bootJar`);
    if (!await portIsFree(APP_PORT)) throw new Error(`port ${APP_PORT} already in use (set RUN_APP_PORT)`);
    const logFile = join(OUT, 'app.log');
    const log = openSync(logFile, 'w');
    const app = spawn('java', ['-jar', JAR], {
        stdio: ['ignore', log, log],
        env: {
            ...process.env,
            PORT: String(APP_PORT),
            POSTGRES_url: `jdbc:postgresql://127.0.0.1:${DB_PORT}/postgres`,
            POSTGRES_username: 'postgres',
            POSTGRES_password: 'run',
        },
    });
    closeSync(log);
    cleanups.push(() => app.kill());
    // The server answers before the CSV is seeded: wait for a non-zero count
    await waitFor('the app', async () => {
        if (app.exitCode !== null) throw new Error(`java exited ${app.exitCode}, see ${logFile}`);
        if (!readFileSync(logFile, 'utf8').includes('Started SpringMain')) return false;
        const response = await fetch(`${BASE}/reminder/word/remaining`);
        return response.ok && (await response.json()).countToLearn > 0;
    }, 90_000);
};

let send;

const startBrowser = async () => {
    if (!BROWSER) throw new Error('no Edge/Chrome found: set RUN_BROWSER');
    const profile = mkdtempSync(join(tmpdir(), 'reminder-run-'));
    const browser = spawn(BROWSER, [
        '--headless=new', '--remote-debugging-port=0', `--user-data-dir=${profile}`,
        '--no-first-run', '--mute-audio', '--window-size=1280,900', 'about:blank',
    ], {stdio: 'ignore'});
    cleanups.push(async () => {
        // Browser.close ends the whole process tree; kill() alone leaves Edge children holding the profile
        await send?.('Browser.close', {}, false).catch(() => {
        });
        browser.kill();
        await sleep(500);
        rmSync(profile, {recursive: true, force: true, maxRetries: 10, retryDelay: 200});
    });

    const [port, path] = await waitFor('the browser', () => {
        const lines = readFileSync(join(profile, 'DevToolsActivePort'), 'utf8').split('\n');
        return lines.length > 1 && lines;
    });
    const socket = new WebSocket(`ws://127.0.0.1:${port}${path}`);
    await new Promise((ok, ko) => {
        socket.onopen = ok;
        socket.onerror = () => ko(new Error('CDP connection failed'));
    });

    const pending = new Map();
    let id = 0;
    let sessionId;
    socket.onmessage = ({data}) => {
        const message = JSON.parse(data);
        if (message.id) {
            const {ok, ko} = pending.get(message.id);
            pending.delete(message.id);
            message.error ? ko(new Error(message.error.message)) : ok(message.result);
        } else if (message.method === 'Runtime.consoleAPICalled') {
            consoleLines.push(`${message.params.type}: ${message.params.args.map((a) => a.value ?? a.description).join(' ')}`);
        } else if (message.method === 'Runtime.exceptionThrown') {
            consoleLines.push(`exception: ${message.params.exceptionDetails.exception?.description}`);
        } else if (message.method === 'Log.entryAdded') {
            consoleLines.push(`${message.params.entry.level}: ${message.params.entry.text} ${message.params.entry.url ?? ''}`);
        }
    };
    send = (method, params = {}, inPage = true) => new Promise((ok, ko) => {
        pending.set(++id, {ok, ko});
        socket.send(JSON.stringify({id, method, params, sessionId: inPage ? sessionId : undefined}));
    });

    const {targetId} = await send('Target.createTarget', {url: 'about:blank'}, false);
    ({sessionId} = await send('Target.attachToTarget', {targetId, flatten: true}, false));
    for (const domain of ['Page', 'Runtime', 'Log']) await send(`${domain}.enable`);
};

const evaluate = async (expression) => {
    const {result, exceptionDetails} = await send('Runtime.evaluate', {
        expression,
        returnByValue: true,
        awaitPromise: true
    });
    if (exceptionDetails) throw new Error(exceptionDetails.exception?.description ?? exceptionDetails.text);
    return result.value;
};

const textOf = (id) => evaluate(`document.getElementById(${JSON.stringify(id)}).textContent.trim()`);

// The page is idle when a word is shown, no button spins and the input is usable again
const settle = () => waitFor('the page to settle', () => evaluate(`
    document.readyState === 'complete'
    && document.getElementById('word-to-learn-span').textContent !== ''
    && !document.querySelector('button.loading')
    && !document.getElementById('translation-input').disabled`), 15_000);

const open = async () => {
    await send('Page.navigate', {url: `${BASE}/`});
    await settle();
};

const sql = (query) => docker('exec', DB_NAME, 'psql', '-U', 'postgres', '-At', '-c', query).trim();

const currentTranslation = async () => {
    const word = await textOf('word-to-learn-span');
    const example = await evaluate(`document.getElementById('word-example-row').hidden
        ? '' : document.getElementById('word-example').textContent.trim()`);
    const quoted = (text) => `'${text.replaceAll("'", "''")}'`;
    return sql(`select translation
                from word
                where word = ${quoted(word)}
                  and coalesce(sentence, '') = ${quoted(example)}`);
};

const state = async () => evaluate(`(() => {
    const text = (id) => document.getElementById(id).textContent.trim();
    const feedback = document.getElementById('result-feedback');
    const shown = feedback.style.visibility === 'visible';
    return {
        word: text('word-to-learn-span'),
        progress: text('word-progress-label') + ' ' + text('word-progress-count'),
        stats: [text('remaining-words-count-to-learn-span'), text('remaining-words-count-to-confirm-span')],
        feedback: shown ? {class: feedback.className, translation: text('real-translation-span'), message: text('progress-message')} : null,
        error: text('error-span') || null,
    };
})()`);

// Real key/mouse events (not element.value / element.click()) so focus and Enter handling are exercised
const pressEnter = async () => {
    const key = {key: 'Enter', code: 'Enter', windowsVirtualKeyCode: 13, text: '\r'};
    await send('Input.dispatchKeyEvent', {type: 'keyDown', ...key});
    await send('Input.dispatchKeyEvent', {type: 'keyUp', ...key});
};

const click = async (selector) => {
    const point = await evaluate(`(() => {
        const el = document.querySelector(${JSON.stringify(selector)});
        if (!el || el.hidden || el.disabled) return null;
        el.scrollIntoView({block: 'nearest'});
        const r = el.getBoundingClientRect();
        return r.width ? {x: r.x + r.width / 2, y: r.y + r.height / 2} : null;
    })()`);
    if (!point) throw new Error(`${selector} is missing, hidden or disabled`);
    for (const type of ['mousePressed', 'mouseReleased']) {
        await send('Input.dispatchMouseEvent', {type, ...point, button: 'left', clickCount: 1});
    }
};

const answer = async (text = '') => {
    await evaluate(`(() => {
        const input = document.getElementById('translation-input');
        input.focus();
        input.value = '';
    })()`);
    if (text) await send('Input.insertText', {text});
    await pressEnter();
    await waitFor('the result', () => evaluate(`
        document.getElementById('result-feedback').style.visibility === 'visible'
        || document.getElementById('error-span').textContent !== ''`), 15_000);
    await settle();
    await sleep(300); // stats refresh is fire-and-forget
    return state();
};

const commands = {
    state,
    // Type a translation + Enter. No argument = empty (wrong) answer.
    answer: (text) => answer(text),
    right: async () => answer(await currentTranslation()),
    translation: currentTranslation,
    next: async () => {
        await click('#next-button');
        await settle();
        return state();
    },
    reload: async () => {
        await open();
        return state();
    },
    ss: async (name = 'screen') => {
        await sleep(500); // let BeerCSS transitions finish
        const {data} = await send('Page.captureScreenshot', {format: 'png'});
        const file = join(OUT, `${name}.png`);
        writeFileSync(file, Buffer.from(data, 'base64'));
        return file;
    },
    size: async (args) => {
        const [width, height] = args.split(/\s+/).map(Number);
        await send('Emulation.setDeviceMetricsOverride', {width, height, deviceScaleFactor: 1, mobile: width < 600});
        return `${width}x${height}`;
    },
    theme: async (value) => {
        await send('Emulation.setEmulatedMedia', {features: [{name: 'prefers-color-scheme', value}]});
        return value;
    },
    click: async (selector) => {
        await click(selector);
        await sleep(300);
        return state();
    },
    eval: (expression) => evaluate(expression),
    api: async (args) => {
        const [method, path, ...body] = args.split(' ');
        const response = await fetch(`${BASE}${path}`, {
            method,
            headers: body.length ? {'Content-Type': 'application/json'} : {},
            body: body.length ? body.join(' ') : undefined,
        });
        return `${response.status} ${await response.text()}`;
    },
    sql: (query) => sql(query),
    console: () => consoleLines.join('\n') || '(console clean)',
};

const main = async () => {
    mkdirSync(OUT, {recursive: true});
    const input = createInterface({input: process.stdin, terminal: false});
    const lines = input[Symbol.asyncIterator]();

    await startDatabase();
    await startApp();
    await startBrowser();
    await open();
    console.log(`ready ${BASE} (screenshots and app.log in ${OUT})`);
    console.log(JSON.stringify(await state()));

    for (let next = await lines.next(); !next.done; next = await lines.next()) {
        const line = next.value.trim();
        if (!line || line.startsWith('#')) continue;
        const [name] = line.split(' ', 1);
        if (name === 'quit') break;
        console.log(`> ${line}`);
        try {
            if (!Object.hasOwn(commands, name)) throw new Error(`unknown command, use: ${Object.keys(commands).join(' ')} quit`);
            const result = await commands[name](line.slice(name.length + 1) || undefined);
            console.log(typeof result === 'string' ? result : JSON.stringify(result));
        } catch (error) {
            console.log(`ERROR ${error.message}`);
            process.exitCode = 1;
        }
    }
    input.close();
};

let stopping;
const stop = () => stopping ??= (async () => {
    for (const cleanup of cleanups.reverse()) {
        try {
            await cleanup();
        } catch (error) {
            console.error(`cleanup failed: ${error.message}`);
        }
    }
})();

for (const signal of ['SIGINT', 'SIGTERM']) {
    process.on(signal, () => stop().then(() => process.exit(130)));
}

try {
    await main();
} catch (error) {
    console.error(`FAILED ${error.stderr || error.message}`);
    process.exitCode = 1;
} finally {
    await stop();
    process.exit(process.exitCode ?? 0);
}

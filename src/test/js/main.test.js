import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import {loadPage} from './page.js';

const byId = (id) => document.getElementById(id);
const json = (body) => ({ok: true, json: async () => body});
const failure = (text) => ({ok: false, text: async () => text});
const flush = () => new Promise((resolve) => setTimeout(resolve, 0));
const neverAnswers = () => new Promise(() => {});
const pressEnter = () => document.dispatchEvent(new KeyboardEvent('keydown', {key: 'Enter', bubbles: true, cancelable: true}));

const progress = {phase: 'LEARNING', step: 2, total: 3, intervalDays: 0};
const learned = {phase: 'REVIEW', step: 1, total: 8, intervalDays: 1};

const routes = {
    '/reminder/word/remaining': () => json({countToLearn: 2, countToConfirm: 1}),
    '/reminder/word/next': () => json({id: 7, value: 'dog', portuguese: false, progress}),
    '/reminder/word/check': () => json({
        matching: 'MATCHED',
        realTranslation: 'chien',
        translationPortuguese: false,
        progress: learned
    }),
};

const stubFetch = (overrides = {}) => {
    const handlers = {...routes, ...overrides};
    const fetchMock = vi.fn(async (url) => handlers[url]());
    vi.stubGlobal('fetch', fetchMock);
    return fetchMock;
};

const startApp = async () => {
    vi.resetModules();
    await import('../../main/resources/static/js/main.js');
    await flush();
};

describe('main (whole page)', () => {
    let documentListeners;

    beforeEach(() => {
        // The document outlives each test: without their removal, the pages of earlier tests still react to Enter
        documentListeners = vi.spyOn(document, 'addEventListener');
        loadPage();
        vi.stubGlobal('matchMedia', () => ({matches: false, addEventListener: () => {}}));
    });

    afterEach(() => {
        documentListeners.mock.calls.forEach(([type, listener]) => document.removeEventListener(type, listener));
        documentListeners.mockRestore();
        vi.unstubAllGlobals();
    });

    it('loads the stats and the first word on start', async () => {
        stubFetch();

        await startApp();

        expect(byId('word-to-learn-span').textContent).toBe('dog');
        expect(byId('remaining-words-count-to-learn-span').textContent).toBe('2 à apprendre');
        expect(byId('remaining-words-count-to-confirm-span').textContent).toBe('1 en maîtrise');
        expect(document.activeElement).toBe(byId('translation-input'));
        expect(document.body.classList.contains('light')).toBe(true);
    });

    it('shows a placeholder until the stats arrive', async () => {
        let answer;
        stubFetch({'/reminder/word/remaining': () => new Promise((resolve) => answer = resolve)});

        const started = startApp();

        await vi.waitFor(() => expect(byId('remaining-words-count-to-learn-span').textContent).toBe('…'));
        answer(json({countToLearn: 2, countToConfirm: 1}));
        await started;
    });

    it('shows the progress and locks the input while checking', async () => {
        stubFetch({'/reminder/word/check': neverAnswers});
        await startApp();

        byId('submit-button').click();
        await flush();

        expect(byId('submit-button').classList.contains('loading')).toBe(true);
        expect(byId('translation-input').disabled).toBe(true);
    });

    it('ignores Enter while the next word is loading', async () => {
        let nextAnswers = () => json({value: 'dog', portuguese: false, progress});
        const fetchMock = stubFetch({'/reminder/word/next': () => nextAnswers()});
        await startApp();
        byId('submit-button').click();
        await flush();
        nextAnswers = neverAnswers;
        byId('next-button').click();
        fetchMock.mockClear();

        pressEnter();

        expect(byId('next-button').classList.contains('loading')).toBe(true);
        expect(fetchMock).not.toHaveBeenCalled();
    });

    it('clears a previous error when checking', async () => {
        let remainingAnswers = () => failure('stats failed');
        stubFetch({'/reminder/word/remaining': () => remainingAnswers()});
        await startApp();
        remainingAnswers = () => json({countToLearn: 2, countToConfirm: 1});

        byId('submit-button').click();
        await flush();

        expect(byId('error-span').style.display).toBe('none');
    });

    it('clears a previous error when moving to the next word', async () => {
        let remainingAnswers = () => json({countToLearn: 2, countToConfirm: 1});
        stubFetch({'/reminder/word/remaining': () => remainingAnswers()});
        await startApp();
        remainingAnswers = () => failure('stats failed');
        byId('submit-button').click();
        await flush();
        expect(byId('error-span').style.display).toBe('block');

        byId('next-button').click();
        await flush();

        expect(byId('error-span').style.display).toBe('none');
    });

    it('checks a translation and shows the feedback', async () => {
        const fetchMock = stubFetch();
        await startApp();
        byId('translation-input').value = 'chien';

        byId('submit-button').click();
        await flush();

        expect(fetchMock).toHaveBeenCalledWith('/reminder/word/check', expect.objectContaining({
            body: JSON.stringify({proposedTranslation: 'chien', id: 7, secondAttempt: false}),
        }));
        expect(byId('result-feedback').classList.contains('matched')).toBe(true);
        expect(byId('real-translation-span').textContent).toBe('chien');
        expect(byId('progress-message').textContent).toBe('Appris ! Prochaine révision demain');
        expect(byId('word-progress-label').textContent).toBe('Révision');
        expect(byId('translation-input').disabled).toBe(false);
        expect(byId('submit-button').classList.contains('loading')).toBe(false);
    });

    it('shows the sentence of the next word', async () => {
        stubFetch({
            '/reminder/word/next': () => json({id: 7, value: 'or', portuguese: false, progress, example: 'En or.'}),
        });

        await startApp();

        expect(byId('word-example').textContent).toBe('En or.');
    });

    it('moves to the next word when clicking "Suivant"', async () => {
        const words = ['dog', 'cat'];
        stubFetch({'/reminder/word/next': () => json({value: words.shift(), portuguese: false, progress})});
        await startApp();
        byId('submit-button').click();
        await flush();

        byId('next-button').click();
        await flush();

        expect(byId('word-to-learn-span').textContent).toBe('cat');
        expect(byId('submit-button').hidden).toBe(false);
        expect(byId('next-button').hidden).toBe(true);
    });

    it('refreshes the stats after checking a translation', async () => {
        let countToLearn = 2;
        stubFetch({'/reminder/word/remaining': () => json({countToLearn: countToLearn--, countToConfirm: 1})});
        await startApp();

        byId('submit-button').click();
        await flush();

        expect(byId('remaining-words-count-to-learn-span').textContent).toBe('1 à apprendre');
    });

    const submit = async () => {
        byId('submit-button').click();
        await flush();
    };

    const stubSpeech = () => {
        const speak = vi.fn();
        vi.stubGlobal('speechSynthesis', {speak, cancel: vi.fn()});
        vi.stubGlobal('SpeechSynthesisUtterance', class {
            constructor(text) {
                this.text = text;
            }
        });
        return speak;
    };

    it('speaks a Portuguese word automatically and again on button click', async () => {
        const speak = stubSpeech();
        stubFetch({'/reminder/word/next': () => json({value: 'cão', portuguese: true, progress})});
        await startApp();

        expect(speak).toHaveBeenCalledTimes(1);
        expect(speak.mock.calls[0][0]).toMatchObject({text: 'cão', lang: 'pt-PT'});

        expect(byId('speak-word-button').hidden).toBe(false);
        byId('speak-word-button').click();

        expect(speak).toHaveBeenCalledTimes(2);
    });

    it('does not speak a French word automatically', async () => {
        const speak = stubSpeech();
        stubFetch();

        await startApp();

        expect(speak).not.toHaveBeenCalled();
    });

    it('speaks a Portuguese correction automatically after checking and again on button click', async () => {
        const speak = stubSpeech();
        stubFetch({
            '/reminder/word/check': () => json({
                matching: 'MATCHED',
                realTranslation: 'cão',
                translationPortuguese: true,
                progress
            }),
        });
        await startApp();

        byId('submit-button').click();
        await flush();

        expect(speak).toHaveBeenCalledTimes(1);
        expect(speak.mock.calls[0][0]).toMatchObject({text: 'cão', lang: 'pt-PT'});

        byId('speak-translation-button').click();

        expect(speak).toHaveBeenCalledTimes(2);
        expect(speak.mock.calls[1][0]).toMatchObject({text: 'cão'});
    });

    it('speaks the Portuguese sentences on button click', async () => {
        const speak = stubSpeech();
        stubFetch({
            '/reminder/word/next': () => json({value: 'cão', portuguese: true, progress, example: 'O cão ladra.'}),
            '/reminder/word/check': () => json({
                matching: 'MATCHED',
                realTranslation: 'gato',
                translationPortuguese: true,
                translationExample: 'O gato dorme.',
                progress,
            }),
        });
        await startApp();
        await submit();
        speak.mockClear();

        byId('speak-word-example-button').click();
        byId('speak-translation-example-button').click();

        expect(speak.mock.calls.map(([utterance]) => utterance.text)).toEqual(['O cão ladra.', 'O gato dorme.']);
    });

    it('keeps the speak buttons hidden when speech is not supported', async () => {
        vi.stubGlobal('speechSynthesis', undefined);
        stubFetch({'/reminder/word/next': () => json({value: 'cão', portuguese: true, progress})});

        await startApp();

        expect(byId('speak-word-button').hidden).toBe(true);
    });

    it('moves to the next word with Enter once the feedback is visible', async () => {
        const fetchMock = stubFetch();
        await startApp();
        byId('submit-button').click();
        await flush();
        fetchMock.mockClear();

        pressEnter();
        await flush();

        expect(fetchMock).toHaveBeenCalledWith('/reminder/word/next');
        expect(byId('result-feedback').style.visibility).toBe('hidden');
    });

    it('does not move on with Enter before any feedback', async () => {
        const fetchMock = stubFetch();
        await startApp();
        fetchMock.mockClear();
        byId('next-button').focus();

        pressEnter();
        await flush();

        expect(fetchMock).not.toHaveBeenCalled();
    });

    const almost = () => json({matching: 'ALMOST', realTranslation: null, translationPortuguese: false, progress});
    const sentSecondAttempts = (fetchMock) => fetchMock.mock.calls
        .filter(([url]) => url === '/reminder/word/check')
        .map(([, options]) => JSON.parse(options.body).secondAttempt);

    it('offers a second attempt after a near miss', async () => {
        const answers = [almost, routes['/reminder/word/check']];
        const fetchMock = stubFetch({'/reminder/word/check': () => answers.shift()()});
        await startApp();
        byId('translation-input').value = 'chein';

        await submit();

        expect(byId('result-feedback').classList.contains('almost')).toBe(true);
        expect(byId('word-progress-count').textContent).toBe('2/3');
        expect(byId('translation-input').value).toBe('chein');
        expect(document.activeElement).toBe(byId('translation-input'));

        await submit();

        expect(sentSecondAttempts(fetchMock)).toEqual([false, true]);
        expect(byId('result-feedback').classList.contains('matched')).toBe(true);
    });

    it('does not skip the word with Enter during the second attempt', async () => {
        const fetchMock = stubFetch({'/reminder/word/check': almost});
        await startApp();
        await submit();
        byId('translation-input').blur();
        fetchMock.mockClear();

        pressEnter();
        await flush();

        expect(fetchMock).not.toHaveBeenCalled();
    });

    it('starts again with a first attempt on the next word and after a graded answer', async () => {
        const answers = [almost, routes['/reminder/word/check'], routes['/reminder/word/check'], almost, routes['/reminder/word/check']];
        const fetchMock = stubFetch({'/reminder/word/check': () => answers.shift()()});
        await startApp();
        await submit();
        await submit();
        await submit();
        byId('next-button').click();
        await flush();
        await submit();
        await submit();

        expect(sentSecondAttempts(fetchMock)).toEqual([false, true, false, false, true]);
    });

    it('shows the server error and re-enables the controls when the check fails', async () => {
        stubFetch({'/reminder/word/check': () => failure('check failed')});
        await startApp();

        byId('submit-button').click();
        await flush();

        expect(byId('error-span').textContent).toBe('check failed');
        expect(byId('error-span').style.display).toBe('block');
        expect(byId('translation-input').disabled).toBe(false);
        expect(byId('submit-button').classList.contains('loading')).toBe(false);
    });

    it('shows the error when the next word cannot be loaded', async () => {
        stubFetch({'/reminder/word/next': () => failure('no word')});

        await startApp();

        expect(byId('error-span').textContent).toBe('no word');
        expect(byId('next-button').disabled).toBe(false);
    });

    it('shows a network failure as an error', async () => {
        stubFetch({
            '/reminder/word/remaining': () => {
                throw new Error('offline');
            },
        });

        await startApp();

        expect(byId('error-span').textContent).toBe('offline');
    });
});

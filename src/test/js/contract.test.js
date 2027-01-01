import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import checkRequest from '../resources/contract/check-request.json';
import checkResponse from '../resources/contract/check-response.json';
import nextWord from '../resources/contract/next.json';
import remaining from '../resources/contract/remaining.json';
import {loadPage} from './page.js';

const byId = (id) => document.getElementById(id);
const json = (body) => ({ok: true, json: async () => body});
const flush = () => new Promise((resolve) => setTimeout(resolve, 0));

describe('API contract shared with the backend tests', () => {
    let documentListeners;
    let fetchMock;
    let spoken;

    const submit = async (translation) => {
        byId('translation-input').value = translation;
        byId('submit-button').click();
        await flush();
    };

    beforeEach(async () => {
        documentListeners = vi.spyOn(document, 'addEventListener');
        loadPage();
        spoken = [];
        const checkAnswers = [{...checkResponse, matching: 'ALMOST'}, checkResponse];
        const routes = {
            '/reminder/word/remaining': () => json(remaining),
            '/reminder/word/next': () => json(nextWord),
            '/reminder/word/check': () => json(checkAnswers.shift()),
        };
        fetchMock = vi.fn(async (url) => routes[url]());
        vi.stubGlobal('fetch', fetchMock);
        vi.stubGlobal('matchMedia', () => ({matches: false, addEventListener: () => {}}));
        vi.stubGlobal('speechSynthesis', {cancel: () => {}, speak: (utterance) => spoken.push(utterance.text)});
        vi.stubGlobal('SpeechSynthesisUtterance', function (text) {
            this.text = text;
        });
        vi.resetModules();
        await import('../../main/resources/static/js/main.js');
        await flush();
    });

    afterEach(() => {
        documentListeners.mock.calls.forEach(([type, listener]) => document.removeEventListener(type, listener));
        documentListeners.mockRestore();
        vi.unstubAllGlobals();
    });

    it('displays the remaining counts', () => {
        expect(byId('remaining-words-count-to-learn-span').textContent).toBe('1 à apprendre');
        expect(byId('remaining-words-count-to-confirm-span').textContent).toBe('2 en maîtrise');
    });

    it('displays and speaks the next word', () => {
        expect(byId('word-to-learn-span').textContent).toBe(nextWord.value);
        expect(byId('word-example').textContent).toBe(nextWord.example);
        expect(byId('word-progress-label').textContent).toBe('Révision');
        expect(byId('word-progress-count').textContent).toBe('2/8');
        expect(spoken).toEqual([nextWord.value]);
    });

    it('sends the expected request and displays the answer', async () => {
        await submit(checkRequest.proposedTranslation);
        await submit(checkRequest.proposedTranslation);

        const [, request] = fetchMock.mock.calls.findLast(([url]) => url === '/reminder/word/check');
        expect(JSON.parse(request.body)).toEqual(checkRequest);
        expect(byId('real-translation-span').textContent).toBe(checkResponse.realTranslation);
        expect(byId('translation-example').textContent).toBe(checkResponse.translationExample);
        expect(byId('result-feedback').classList.contains('not-matched')).toBe(true);
        expect(byId('word-progress-label').textContent).toBe('Révision');
        expect(byId('word-progress-count').textContent).toBe('0/8');
        expect(byId('progress-message').textContent).toBe('Progression remise à zéro, à revoir demain');
        expect(spoken).toEqual([nextWord.value, checkResponse.realTranslation]);
    });
});

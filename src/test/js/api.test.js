import {describe, expect, it, vi} from 'vitest';
import {createApi} from '../../main/resources/static/js/api.js';

const ok = (body) => ({ok: true, json: async () => body});
const ko = (text) => ({ok: false, text: async () => text});

describe('api', () => {
    it('fetches the remaining stats', async () => {
        const fetchFn = vi.fn().mockResolvedValue(ok({countToLearn: 3, countToConfirm: 4}));

        expect(await createApi(fetchFn).fetchRemaining()).toEqual({countToLearn: 3, countToConfirm: 4});
        expect(fetchFn).toHaveBeenCalledWith('/reminder/word/remaining');
    });

    it('fetches the next word with its language flag', async () => {
        const fetchFn = vi.fn().mockResolvedValue(ok({value: 'dog', portuguese: true}));

        expect(await createApi(fetchFn).fetchNextWord()).toEqual({value: 'dog', portuguese: true});
        expect(fetchFn).toHaveBeenCalledWith('/reminder/word/next');
    });

    it('posts the translation attempt', async () => {
        const result = {matching: 'MATCHED', realTranslation: 'chien'};
        const fetchFn = vi.fn().mockResolvedValue(ok(result));

        expect(await createApi(fetchFn).checkTranslation('dog', 'chien')).toEqual(result);
        expect(fetchFn).toHaveBeenCalledWith('/reminder/word/check', {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({proposedTranslation: 'chien', wordToLearn: 'dog', secondAttempt: false}),
        });
    });

    it('tells the server about a second attempt', async () => {
        const fetchFn = vi.fn().mockResolvedValue(ok({matching: 'MATCHED'}));

        await createApi(fetchFn).checkTranslation('dog', 'chien', true);

        expect(JSON.parse(fetchFn.mock.calls[0][1].body).secondAttempt).toBe(true);
    });

    it('throws the server message on a non-OK response', async () => {
        const api = createApi(vi.fn().mockResolvedValue(ko('boom')));

        await expect(api.fetchNextWord()).rejects.toThrow('boom');
        await expect(api.fetchRemaining()).rejects.toThrow('boom');
        await expect(api.checkTranslation('a', 'b')).rejects.toThrow('boom');
    });
});

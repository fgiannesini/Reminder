import {describe, expect, it, vi} from 'vitest';
import {createSpeaker} from '../../main/resources/static/js/speech.js';

class FakeUtterance {
    constructor(text) {
        this.text = text;
    }
}

describe('speech', () => {
    it('cancels any current speech then speaks in European Portuguese', () => {
        const synth = {cancel: vi.fn(), speak: vi.fn()};

        createSpeaker(synth, FakeUtterance).speak('olá');

        expect(synth.cancel).toHaveBeenCalledTimes(1);
        expect(synth.speak.mock.calls[0][0]).toMatchObject({text: 'olá', lang: 'pt-PT'});
    });

    it.each(['pt-PT', 'pt_PT'])('picks the %s voice over a Brazilian one', (lang) => {
        const voices = [{lang: 'pt-BR'}, {lang}];
        const synth = {cancel: vi.fn(), speak: vi.fn(), getVoices: () => voices};

        createSpeaker(synth, FakeUtterance).speak('olá');

        expect(synth.speak.mock.calls[0][0].voice).toBe(voices[1]);
    });

    it('leaves the voice to the browser without a European Portuguese one', () => {
        const synth = {cancel: vi.fn(), speak: vi.fn(), getVoices: () => [{lang: 'pt-BR'}]};

        createSpeaker(synth, FakeUtterance).speak('olá');

        expect(synth.speak.mock.calls[0][0].voice).toBeUndefined();
    });

    it('ignores empty text', () => {
        const synth = {cancel: vi.fn(), speak: vi.fn()};

        createSpeaker(synth, FakeUtterance).speak('');

        expect(synth.speak).not.toHaveBeenCalled();
    });

    it('reports itself unsupported without speechSynthesis and does not throw', () => {
        const speaker = createSpeaker(undefined, FakeUtterance);

        expect(speaker.isSupported).toBe(false);
        expect(() => speaker.speak('olá')).not.toThrow();
    });
});

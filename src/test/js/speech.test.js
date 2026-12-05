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

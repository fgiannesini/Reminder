const PORTUGUESE_LANG = 'pt-PT';

export const createSpeaker = (
    synth = globalThis.speechSynthesis,
    UtteranceCtor = globalThis.SpeechSynthesisUtterance,
) => {
    const isSupported = Boolean(synth && UtteranceCtor);
    return {
        isSupported,
        speak: (text) => {
            if (!isSupported || !text) return;
            const utterance = new UtteranceCtor(text);
            utterance.lang = PORTUGUESE_LANG;
            utterance.rate = 0.9;
            synth.cancel();
            synth.speak(utterance);
        },
    };
};

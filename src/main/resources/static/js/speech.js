export const PORTUGUESE_LANG = 'pt-PT';

// Android reports locales as pt_PT rather than pt-PT.
const isEuropeanPortuguese = (voice) =>
    voice.lang.replace('_', '-').toLowerCase().startsWith(PORTUGUESE_LANG.toLowerCase());

export const createSpeaker = (
    synth = globalThis.speechSynthesis,
    UtteranceCtor = globalThis.SpeechSynthesisUtterance,
) => {
    // Voices load asynchronously: ask once early so they are ready at the first speak.
    synth?.getVoices?.();
    return {
        isSupported: Boolean(synth && UtteranceCtor),
        speak: (text) => {
            if (!synth || !UtteranceCtor || !text) return;
            const utterance = new UtteranceCtor(text);
            utterance.lang = PORTUGUESE_LANG;
            // lang alone may be answered with a Brazilian voice (seen on Firefox for Android).
            const voice = synth.getVoices?.().find(isEuropeanPortuguese);
            if (voice) utterance.voice = voice;
            utterance.rate = 0.9;
            synth.cancel();
            synth.speak(utterance);
        },
    };
};

package com.fgiannesini;

public record Example(String sentence, String translationSentence) {

    public static final Example NONE = new Example(null, null);

    Example inverse() {
        return new Example(translationSentence, sentence);
    }
}

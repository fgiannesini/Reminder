package com.fgiannesini.storage;

/**
 * @param wordToLearnPortuguese language of {@code wordToLearn}; {@code null} for rows stored before the language was persisted
 */
public record WordKey(String wordToLearn, String translation, Boolean wordToLearnPortuguese) {

    public WordKey(String wordToLearn, String translation) {
        this(wordToLearn, translation, null);
    }
}

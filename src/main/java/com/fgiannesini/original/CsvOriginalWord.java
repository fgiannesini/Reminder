package com.fgiannesini.original;

import com.fgiannesini.Example;
import com.fgiannesini.Word;
import com.opencsv.bean.CsvBindByPosition;

public class CsvOriginalWord {

    @CsvBindByPosition(position = 0)
    private String word;
    @CsvBindByPosition(position = 1)
    private String translation;
    @CsvBindByPosition(position = 2)
    private String sentence;
    @CsvBindByPosition(position = 3)
    private String translationSentence;

    public CsvOriginalWord() {
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public Word toWord() {
        if (isBlank(word) || isBlank(translation)) {
            throw new IllegalWordFormatException("word: " + this.word + " | translation:" + this.translation);
        }
        if (isBlank(sentence) != isBlank(translationSentence)) {
            throw new IllegalWordFormatException("word: " + this.word + " | only one example sentence");
        }
        var example = isBlank(sentence) ? Example.NONE : new Example(sentence, translationSentence);
        return new Word(word, translation).withExample(example);
    }
}

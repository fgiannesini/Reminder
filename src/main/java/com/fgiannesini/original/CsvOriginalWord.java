package com.fgiannesini.original;

import com.fgiannesini.Word;
import com.opencsv.bean.CsvBindByPosition;

public class CsvOriginalWord {

    @CsvBindByPosition(position = 0)
    private String word;
    @CsvBindByPosition(position = 1)
    private String translation;

    public CsvOriginalWord() {
    }

    public Word toWord() {
        if (word == null || word.isBlank() || translation == null || translation.isBlank()) {
            throw new IllegalWordFormatException("word: " + this.word + " | translation:" + this.translation);
        }
        return new Word(word, translation);
    }
}

package com.fgiannesini.web.storage;

public interface WordCardProjection {
    Long getId();

    String getWord();

    String getTranslation();

    String getSentence();

    String getTranslationSentence();
}

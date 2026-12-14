package com.fgiannesini.storage;

import com.fgiannesini.Example;
import com.fgiannesini.Word;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface StorageHandler {
    List<StoredCard> loadCards();

    void save(List<Word> words);

    Word find(long id);

    void update(Word word);

    List<Word> getNextWords(int limit, LocalDateTime localDateTime, Collection<String> excludedTranslations);

    void delete(List<Long> ids);

    void updateExamples(Map<Long, Example> examples);

    long getRemainingWordsCountToLearn();

    long getRemainingWordsCountToConfirm();
}

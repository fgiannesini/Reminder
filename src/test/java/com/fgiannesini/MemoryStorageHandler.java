package com.fgiannesini;

import com.fgiannesini.storage.StorageHandler;
import com.fgiannesini.storage.StoredCard;
import com.fgiannesini.storage.WordKey;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class MemoryStorageHandler implements StorageHandler {

    private final List<Word> words;
    private Word updatedWord;

    public MemoryStorageHandler(Word... words) {
        this.words = Arrays.stream(words).collect(Collectors.toList());
    }

    public List<Word> getWords() {
        return this.words;
    }

    @Override
    public List<StoredCard> loadCards() {
        return IntStream.range(0, this.words.size())
                .mapToObj(i -> {
                    var word = this.words.get(i);
                    return new StoredCard(i, new WordKey(word.wordToLearn(), word.translation()), word.example());
                })
                .toList();
    }

    @Override
    public void save(List<Word> words) {
        this.words.addAll(words);
    }

    @Override
    public Word find(long id) {
        return this.words.get((int) id);
    }

    @Override
    public void update(Word word) {
        updatedWord = word;
    }

    @Override
    public List<Word> getNextWords(int limit, LocalDateTime localDateTime, Collection<String> excludedTranslations) {
        return this.words.stream()
                .filter(w -> w.smRepetition().nextReview() == null || !w.smRepetition().nextReview().isAfter(localDateTime))
                .filter(w -> !excludedTranslations.contains(w.translation()))
                .limit(limit)
                .toList();
    }

    @Override
    public void delete(List<Long> ids) {
        ids.stream()
                .sorted(Comparator.reverseOrder())
                .forEach(id -> this.words.remove(id.intValue()));
    }

    @Override
    public void updateExamples(Map<Long, Example> examples) {
        examples.forEach((id, example) ->
                this.words.set(id.intValue(), this.words.get(id.intValue()).withExample(example)));
    }

    @Override
    public long getRemainingWordsCountToLearn() {
        throw new UnsupportedOperationException("Counts are tested against the database");
    }

    @Override
    public long getRemainingWordsCountToConfirm() {
        throw new UnsupportedOperationException("Counts are tested against the database");
    }

    public Word getUpdatedWord() {
        return updatedWord;
    }
}

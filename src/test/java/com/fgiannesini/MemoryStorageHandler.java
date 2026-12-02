package com.fgiannesini;

import com.fgiannesini.storage.StorageHandler;
import com.fgiannesini.storage.WordKey;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class MemoryStorageHandler implements StorageHandler {

    private final List<Word> words;
    private final Set<String> unknownLanguage = new java.util.HashSet<>();
    private Word updatedWord;

    public MemoryStorageHandler(Word... words) {
        this.words = Arrays.stream(words).collect(Collectors.toList());
    }

    public List<Word> getWords() {
        return this.words;
    }

    @Override
    public List<WordKey> loadKeys() {
        return this.words.stream()
                .map(w -> new WordKey(w.wordToLearn(), w.translation(),
                        unknownLanguage.contains(w.wordToLearn()) ? null : w.wordToLearnPortuguese()))
                .toList();
    }

    /** Simulates rows stored before the language was persisted. */
    public MemoryStorageHandler withUnknownLanguage() {
        words.forEach(w -> unknownLanguage.add(w.wordToLearn()));
        return this;
    }

    @Override
    public void updateLanguages(List<WordKey> keys) {
        keys.forEach(key -> {
            unknownLanguage.remove(key.wordToLearn());
            words.replaceAll(w -> w.wordToLearn().equals(key.wordToLearn())
                    ? new Word(w.wordToLearn(), w.translation(), w.checkedCount(), w.smRepetition(), key.wordToLearnPortuguese())
                    : w);
        });
    }

    @Override
    public void save(List<Word> words) {
        this.words.addAll(words);
    }

    @Override
    public Word find(String wordToLearn) {
        return null;
    }

    @Override
    public void update(Word word) {
        updatedWord = word;
    }

    @Override
    public List<Word> getNextWords(int limit, LocalDateTime localDateTime, Collection<String> excludedTranslations) {
        return this.words.stream()
                .filter(w -> !w.isMastered())
                .filter(w -> w.smRepetition().nextReview() == null || !w.smRepetition().nextReview().isAfter(localDateTime))
                .filter(w -> !excludedTranslations.contains(w.translation()))
                .toList();
    }

    @Override
    public void delete(List<WordKey> keys) {
        Set<String> toRemove = keys.stream().map(WordKey::wordToLearn).collect(Collectors.toSet());
        this.words.removeIf(w -> toRemove.contains(w.wordToLearn()));
    }

    @Override
    public long getRemainingWordsCountToLearn() {
        return this.words.stream().filter(Word::isLearningPhase).count();
    }

    @Override
    public long getRemainingWordsCountToConfirm() {
        return this.words.stream().filter(Word::isInConfirmationPhase).count();
    }

    public Word getUpdatedWord() {
        return updatedWord;
    }
}

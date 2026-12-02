package com.fgiannesini.web.storage;

import com.fgiannesini.SmRepetition;
import com.fgiannesini.Word;
import com.fgiannesini.storage.StorageHandler;
import com.fgiannesini.storage.WordKey;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

public class DatabaseStorageHandler implements StorageHandler {

    private final WordRepository wordRepository;

    public DatabaseStorageHandler(WordRepository wordRepository) {
        this.wordRepository = wordRepository;
    }

    @Override
    public List<WordKey> loadKeys() {
        return wordRepository.findAllProjectedBy().stream()
                .map(p -> new WordKey(p.getWord(), p.getTranslation(), p.getWordToLearnPortuguese()))
                .toList();
    }

    @Override
    public void save(List<Word> words) {
        var wordDaos = words.stream()
                .map(WordDao::fromWord)
                .toList();
        wordRepository.saveAll(wordDaos);
    }

    @Override
    public Word find(String wordToLearn) {
        return wordRepository.findById(wordToLearn)
                .map(WordDao::toWord)
                .orElseThrow(() -> new NoSuchElementException("Word not found: " + wordToLearn));
    }

    @Override
    public void update(Word word) {
        wordRepository.save(WordDao.fromWord(word));
    }

    @Override
    public List<Word> getNextWords(int limit, LocalDateTime localDateTime, Collection<String> excludedTranslations) {
        var exclusion = excludedTranslations.isEmpty() ? List.of("") : excludedTranslations;
        return wordRepository.getTopOrderByNextReview(limit, localDateTime, SmRepetition.MASTERY_REPETITIONS, exclusion)
                .stream()
                .map(WordDao::toWord)
                .toList();
    }

    @Override
    public void delete(List<WordKey> wordsToDelete) {
        wordRepository.deleteAllById(wordsToDelete.stream().map(WordKey::wordToLearn).toList());
    }

    @Override
    public void updateLanguages(List<WordKey> words) {
        var languageByWord = words.stream()
                .collect(Collectors.toMap(WordKey::wordToLearn, WordKey::wordToLearnPortuguese, (a, b) -> a));
        var wordDaos = wordRepository.findAllById(languageByWord.keySet());
        wordDaos.forEach(dao -> dao.setWordToLearnPortuguese(languageByWord.get(dao.getWord())));
        wordRepository.saveAll(wordDaos);
    }

    @Override
    public long getRemainingWordsCountToLearn() {
        return wordRepository.countByNextReviewIsNull();
    }

    @Override
    public long getRemainingWordsCountToConfirm() {
        return wordRepository.countBySmRepetitionsGreaterThanEqualAndSmRepetitionsLessThan(1, SmRepetition.MASTERY_REPETITIONS);
    }
}

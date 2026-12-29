package com.fgiannesini.web.storage;

import com.fgiannesini.Example;
import com.fgiannesini.SmRepetition;
import com.fgiannesini.Word;
import com.fgiannesini.storage.StorageHandler;
import com.fgiannesini.storage.StoredCard;
import com.fgiannesini.storage.WordKey;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

public class DatabaseStorageHandler implements StorageHandler {

    private final WordRepository wordRepository;

    public DatabaseStorageHandler(WordRepository wordRepository) {
        this.wordRepository = wordRepository;
    }

    @Override
    public List<StoredCard> loadCards() {
        return wordRepository.findAllProjectedBy().stream()
                .map(p -> new StoredCard(p.getId(), new WordKey(p.getWord(), p.getTranslation()),
                        new Example(p.getSentence(), p.getTranslationSentence())))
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
    public Word find(long id) {
        return wordRepository.findById(id)
                .map(WordDao::toWord)
                .orElseThrow(() -> new NoSuchElementException("Word not found: " + id));
    }

    @Override
    public void update(Word word) {
        var sm = word.smRepetition();
        wordRepository.updateProgress(word.id(), word.checkedCount(), sm.nextReview(), sm.repetitions(),
                sm.easeFactor(), sm.intervalDays());
    }

    @Override
    public List<Word> getNextWords(int limit, LocalDateTime localDateTime, Collection<String> excludedTranslations) {
        return wordRepository.getTopOrderByNextReview(limit, localDateTime, SmRepetition.MASTERY_REPETITIONS, excludedTranslations.toArray(String[]::new))
                .stream()
                .map(WordDao::toWord)
                .toList();
    }

    @Override
    public void delete(List<Long> ids) {
        wordRepository.deleteByIdIn(ids);
    }

    @Override
    @Transactional
    public void updateExamples(Map<Long, Example> examples) {
        wordRepository.findAllById(examples.keySet())
                .forEach(wordDao -> wordDao.setExample(examples.get(wordDao.getId())));
    }

    @Override
    public long getRemainingWordsCountToLearn() {
        return wordRepository.countByNextReviewIsNull();
    }

    @Override
    public long getRemainingWordsCountToConfirm() {
        return wordRepository.countWordsToConfirm(SmRepetition.MASTERY_REPETITIONS);
    }
}

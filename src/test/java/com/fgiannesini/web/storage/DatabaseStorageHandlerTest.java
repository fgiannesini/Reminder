package com.fgiannesini.web.storage;

import com.fgiannesini.Example;
import com.fgiannesini.SmRepetition;
import com.fgiannesini.Word;
import com.fgiannesini.storage.StorageHandler;
import com.fgiannesini.storage.StoredCard;
import com.fgiannesini.web.TestContainerIntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import jakarta.transaction.Transactional;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

class DatabaseStorageHandlerTest implements TestContainerIntegrationTest {

    @Autowired
    private StorageHandler storageHandler;

    @Autowired
    private WordRepository wordRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private static Word schedule(Word word) {
        return new Word(word.wordToLearn(), word.translation(), word.checkedCount(), word.smRepetition(),
                word.wordToLearnPortuguese());
    }

    private static List<Word> schedules(List<Word> words) {
        return words.stream().map(DatabaseStorageHandlerTest::schedule).toList();
    }

    @Test
    @Transactional
    void Should_save_and_load_words() {
        var words = List.of(
                new Word("ao inves, em vez de", "au lieu de", 2, new SmRepetition(null, 0, 2.5f, 1)),
                new Word("ou seja", "c'est à dire", 5, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1))
        );
        wordRepository.deleteAll();
        wordRepository.flush();
        this.storageHandler.save(words);

        var actual = storedWords();
        var expected = List.of(
                new Word("ao inves, em vez de", "au lieu de", 2, new SmRepetition(null, 0, 2.5f, 1)),
                new Word("ou seja", "c'est à dire", 5, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1))
        );
        Assertions.assertEquals(expected, actual);
    }

    @Test
    @Transactional
    void should_find_a_word() {
        var word = schedule(storageHandler.find(idOf("ou seja")));
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 0, new SmRepetition(null, 0, 2.5f, 1)), word);
    }

    @Test
    @Transactional
    void should_get_no_more_words_than_asked() {
        var actual = storageHandler.getNextWords(2, LocalDateTime.now(), List.of());

        Assertions.assertEquals(2, actual.size());
    }

    @Test
    @Transactional
    void should_update_a_word() {
        storageHandler.update(stored(new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1))));
        var actual = schedule(storageHandler.find(idOf("ou seja")));
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1)), actual);
    }

    @Test
    @Transactional
    void should_get_confirmation_words_before_learning_words_ordered_by_checked_count() {
        storageHandler.update(stored(new Word("ao inves, em vez de", "au lieu de", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1))));
        storageHandler.update(stored(new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 2, 13, 18, 0), 1, 2.5f, 1))));
        storageHandler.update(stored(new Word("au lieu de", "ao inves, em vez de", 2, new SmRepetition(null, 0, 2.5f, 1), false)));

        var actual = schedules(storageHandler.getNextWords(4, LocalDateTime.of(2024, 7, 11, 0, 0), List.of()));

        var expected = List.of(
                new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 2, 13, 18, 0), 1, 2.5f, 1)),
                new Word("ao inves, em vez de", "au lieu de", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1)),
                new Word("au lieu de", "ao inves, em vez de", 2, new SmRepetition(null, 0, 2.5f, 1), false),
                new Word("c'est à dire", "ou seja", 0, new SmRepetition(null, 0, 2.5f, 1), false)
        );
        Assertions.assertEquals(expected, actual);
    }

    @Test
    @Transactional
    void should_exclude_mastered_words() {
        storageHandler.update(stored(new Word("ao inves, em vez de", "au lieu de", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 8, 2.5f, 1))));
        storageHandler.update(stored(new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 2, 13, 18, 0), 8, 2.5f, 1))));

        var actual = schedules(storageHandler.getNextWords(4, LocalDateTime.now(), List.of()));

        var expected = List.of(
                new Word("au lieu de", "ao inves, em vez de", 0, new SmRepetition(null, 0, 2.5f, 1), false),
                new Word("c'est à dire", "ou seja", 0, new SmRepetition(null, 0, 2.5f, 1), false)
        );
        Assertions.assertEquals(expected, actual);
    }

    @Test
    @Transactional
    void should_return_empty_when_all_translations_excluded() {
        var actual = storageHandler.getNextWords(4, LocalDateTime.now(), List.of("au lieu de", "ao inves, em vez de", "c'est à dire", "ou seja"));
        Assertions.assertTrue(actual.isEmpty());
    }

    @Test
    @Transactional
    void should_exclude_words_with_future_next_review() {
        storageHandler.update(stored(new Word("ao inves, em vez de", "au lieu de", 3, new SmRepetition(LocalDateTime.of(2024, 7, 10, 13, 18, 0), 1, 2.5f, 1))));
        storageHandler.update(stored(new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 15, 13, 18, 0), 1, 2.5f, 1))));

        var actual = schedules(storageHandler.getNextWords(4, LocalDateTime.of(2024, 7, 9, 0, 0), List.of()));

        var expected = List.of(
                new Word("au lieu de", "ao inves, em vez de", 0, new SmRepetition(null, 0, 2.5f, 1), false),
                new Word("c'est à dire", "ou seja", 0, new SmRepetition(null, 0, 2.5f, 1), false)
        );
        Assertions.assertEquals(expected, actual);
    }

    @Test
    @Transactional
    void should_exclude_words_by_translation() {
        var actual = schedules(storageHandler.getNextWords(4, LocalDateTime.now(), List.of("c'est à dire")));

        var expected = List.of(
                new Word("ao inves, em vez de", "au lieu de", 0, new SmRepetition(null, 0, 2.5f, 1)),
                new Word("au lieu de", "ao inves, em vez de", 0, new SmRepetition(null, 0, 2.5f, 1), false),
                new Word("c'est à dire", "ou seja", 0, new SmRepetition(null, 0, 2.5f, 1), false)
        );
        Assertions.assertEquals(expected, actual);
    }

    @Test
    @Transactional
    void should_delete() {
        storageHandler.delete(List.of(idOf("ao inves, em vez de"), idOf("ou seja")));

        var actual = storedWords();
        var expected = List.of(
                new Word("au lieu de", "ao inves, em vez de", 0, new SmRepetition(null, 0, 2.5f, 1), false),
                new Word("c'est à dire", "ou seja", 0, new SmRepetition(null, 0, 2.5f, 1), false)
        );
        Assertions.assertEquals(expected, actual);
    }

    @Test
    @Transactional
    void should_delete_all_words_with_a_single_statement() {
        var ids = List.of(idOf("ao inves, em vez de"), idOf("ou seja"));
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        long before = statistics.getPrepareStatementCount();

        storageHandler.delete(ids);
        wordRepository.flush();

        Assertions.assertEquals(1, statistics.getPrepareStatementCount() - before);
    }

    @Test
    @Transactional
    void should_insert_new_words_in_one_batch_without_selecting_them() {
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        long before = statistics.getPrepareStatementCount();

        storageHandler.save(List.of(new Word("um", "un"), new Word("dois", "deux"), new Word("três", "trois")));
        wordRepository.flush();

        long sequenceCallsAndBatchedInsert = statistics.getPrepareStatementCount() - before;
        Assertions.assertTrue(sequenceCallsAndBatchedInsert <= 3);
    }

    @Test
    @Transactional
    void should_keep_several_cards_for_the_same_word() {
        storageHandler.save(List.of(new Word("um", "un"), new Word("um", "une")));
        wordRepository.flush();

        Assertions.assertTrue(storedWords().containsAll(List.of(new Word("um", "un"), new Word("um", "une"))));
    }

    @Test
    @Transactional
    void should_reject_a_word_without_translation() {
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> {
            storageHandler.save(List.of(new Word("um", null, 0, SmRepetition.DEFAULT)));
            wordRepository.flush();
        });
    }

    @Test
    @Transactional
    void should_reject_the_same_card_twice() {
        Assertions.assertThrows(DataIntegrityViolationException.class, () -> {
            storageHandler.save(List.of(new Word("um", "un"), new Word("um", "un")));
            wordRepository.flush();
        });
    }

    @Test
    @Transactional
    void should_update_the_examples() {
        var example = new Example("Ou seja, está feito.", "C'est à dire, c'est fait.");

        storageHandler.updateExamples(Map.of(idOf("ou seja"), example));

        var card = storageHandler.loadCards().stream().filter(c -> c.id() == idOf("ou seja")).map(StoredCard::example);
        Assertions.assertEquals(List.of(example), card.toList());
    }

    @Test
    @Transactional
    void should_get_count_of_words_to_learn() {
        storageHandler.update(stored(new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1))));
        var actual = storageHandler.getRemainingWordsCountToLearn();
        Assertions.assertEquals(3, actual);
    }

    @Test
    @Transactional
    void should_get_count_of_words_to_confirm() {
        storageHandler.update(stored(new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), 1, 2.5f, 1))));
        storageHandler.update(stored(new Word("ao inves, em vez de", "au lieu de", 3, new SmRepetition(LocalDateTime.of(2024, 7, 3, 13, 18, 0), SmRepetition.MASTERY_REPETITIONS, 2.5f, 1))));
        var actual = storageHandler.getRemainingWordsCountToConfirm();
        Assertions.assertEquals(1, actual);
    }

    private long idOf(String wordToLearn) {
        return storageHandler.loadCards().stream()
                .filter(card -> card.key().wordToLearn().equals(wordToLearn))
                .findFirst().orElseThrow()
                .id();
    }

    private Word stored(Word word) {
        return new Word(word.wordToLearn(), word.translation(), word.checkedCount(), word.smRepetition(),
                word.wordToLearnPortuguese(), word.example(), idOf(word.wordToLearn()));
    }

    private List<Word> storedWords() {
        return schedules(wordRepository.findAll().stream().map(WordDao::toWord).toList());
    }
}

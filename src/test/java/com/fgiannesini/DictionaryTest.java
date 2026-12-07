package com.fgiannesini;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Stream;

class DictionaryTest {

    @Test
    void should_create_and_store_all_words_if_not_existing() {
        var storageHandler = new MemoryStorageHandler();
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());
        dictionary.load(List.of(new Word("ao inves, em vez de", "au lieu de"), new Word("ou seja", "c'est à dire")));

        var expected = List.of(new Word("ao inves, em vez de", "au lieu de"), inverse("au lieu de", "ao inves, em vez de"), new Word("ou seja", "c'est à dire"), inverse("c'est à dire", "ou seja"));

        Assertions.assertEquals(expected, storageHandler.getWords());
    }

    @Test
    void should_flag_original_words_as_portuguese_and_their_duplicates_as_not() {
        var storageHandler = new MemoryStorageHandler();
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());
        dictionary.load(List.of(new Word("ou seja", "c'est à dire")));

        var words = storageHandler.getWords();
        Assertions.assertTrue(words.get(0).wordToLearnPortuguese());
        Assertions.assertFalse(words.get(0).translationPortuguese());
        Assertions.assertFalse(words.get(1).wordToLearnPortuguese());
        Assertions.assertTrue(words.get(1).translationPortuguese());
    }

    @Test
    void should_not_flag_a_french_translation_as_portuguese_when_it_is_also_a_portuguese_headword() {
        var storageHandler = new MemoryStorageHandler();
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());
        dictionary.load(List.of(new Word("local", "lieu"), new Word("sítio", "local")));

        var sitio = storageHandler.getWords().stream()
                .filter(w -> w.wordToLearn().equals("sítio"))
                .findFirst().orElseThrow();
        Assertions.assertFalse(sitio.translationPortuguese());
    }

    private static Word inverse(String wordToLearn, String translation) {
        return new Word(wordToLearn, translation, 0, SmRepetition.DEFAULT, false);
    }

    @Test
    void should_synchronize_words() {
        var storageHandler = new MemoryStorageHandler(new Word("ao inves, em vez de", "au lieu de", 1, new SmRepetition(null, 0, 2.5f, 1)), new Word("au lieu de", "ao inves, em vez de", 2, new SmRepetition(null, 0, 2.5f, 1), false), new Word("acender", "allumer", 0, new SmRepetition(null, 1, 2.5f, 1)), new Word("allumer", "acender", 0, new SmRepetition(null, 1, 2.5f, 1), false));

        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        dictionary.load(List.of(new Word("ao inves, em vez de", "au lieu de"), new Word("ou seja", "c'est à dire")));

        var expected = List.of(new Word("ao inves, em vez de", "au lieu de", 1, new SmRepetition(null, 0, 2.5f, 1)), new Word("au lieu de", "ao inves, em vez de", 2, new SmRepetition(null, 0, 2.5f, 1), false), new Word("ou seja", "c'est à dire", 0, new SmRepetition(null, 0, 2.5f, 1)), new Word("c'est à dire", "ou seja", 0, new SmRepetition(null, 0, 2.5f, 1), false));
        Assertions.assertEquals(expected, storageHandler.getWords());
    }

    @Test
    void should_keep_a_word_whose_translation_changed() {
        var storageHandler = new MemoryStorageHandler(new Word("casa", "maison"), inverse("maison", "casa"));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        dictionary.load(List.of(new Word("casa", "demeure")));

        Assertions.assertEquals(List.of(new Word("casa", "demeure"), inverse("demeure", "casa")), storageHandler.getWords());
    }

    @Test
    void should_get_next_word() {
        var dictionary = new Dictionary(new NextGenerator(), new MemoryStorageHandler(), new RecentWordsWindow());
        dictionary.load(List.of(new Word("desligar", "éteindre"), new Word("acender", "allumer")));

        Assertions.assertEquals(new Word("desligar", "éteindre"), dictionary.next());
        Assertions.assertEquals(new Word("acender", "allumer"), dictionary.next());
        Assertions.assertEquals(new Word("desligar", "éteindre"), dictionary.next());
        Assertions.assertEquals(new Word("acender", "allumer"), dictionary.next());
    }

    @Test
    void should_pick_the_next_word_among_the_five_first_candidates() {
        var dictionary = new Dictionary(new NextGenerator(), new MemoryStorageHandler(
                new Word("um", "un"), new Word("dois", "deux"), new Word("três", "trois"),
                new Word("quatro", "quatre"), new Word("cinco", "cinq"), new Word("seis", "six")
        ), new RecentWordsWindow());

        // NextGenerator walks through the candidates one after the other
        var picked = Stream.generate(dictionary::next).limit(6).map(Word::wordToLearn).toList();

        Assertions.assertEquals(List.of("um", "dois", "três", "quatro", "cinco", "um"), picked);
    }

    @Test
    void should_not_return_inverse_of_recently_seen_word_when_other_words_available() {
        var dictionary = new Dictionary(new NextGenerator(),
                new MemoryStorageHandler(
                        new Word("desligar", "éteindre"),
                        new Word("éteindre", "desligar"),
                        new Word("acender", "allumer")),
                new RecentWordsWindow());

        dictionary.next();
        var second = dictionary.next();

        Assertions.assertNotEquals(new Word("éteindre", "desligar"), second);
    }

    @Test
    void should_fallback_to_inverse_when_no_other_word_available() {
        var recentWordsWindow = new RecentWordsWindow();
        recentWordsWindow.add("éteindre");
        var dictionary = new Dictionary(new NextGenerator(),
                new MemoryStorageHandler(new Word("desligar", "éteindre")),
                recentWordsWindow);

        Assertions.assertEquals(new Word("desligar", "éteindre"), dictionary.next());
    }

    @Test
    void should_update() {
        var storageHandler = new MemoryStorageHandler(new Word("desligar", "éteindre"));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        var learnedMoment = LocalDateTime.now();
        dictionary.update(new Word("desligar", "éteindre", 3, new SmRepetition(learnedMoment, 1, 2.5f, 1)));

        Assertions.assertEquals(new Word("desligar", "éteindre", 3, new SmRepetition(learnedMoment, 1, 2.5f, 1)), storageHandler.getUpdatedWord());
    }

    @Test
    void should_check_and_store_the_updated_word() {
        var storageHandler = new MemoryStorageHandler(new Word("desligar", "éteindre"));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        var result = dictionary.check("desligar", "eteindre");

        Assertions.assertEquals(Matching.CLOSED, result.matching());
        Assertions.assertEquals(1, result.word().checkedCount());
        Assertions.assertEquals(result.word(), storageHandler.getUpdatedWord());
    }

    @Test
    void should_reset_learning_when_check_does_not_match() {
        var storageHandler = new MemoryStorageHandler(new Word("desligar", "éteindre", 2, SmRepetition.DEFAULT));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        var result = dictionary.check("desligar", "autre");

        Assertions.assertEquals(Matching.NOT_MATCHED, result.matching());
        Assertions.assertEquals(0, result.word().checkedCount());
    }

    @Test
    void should_get_first_words() {
        var dictionary = new Dictionary(new NextGenerator(), new MemoryStorageHandler(new Word("desligar", "éteindre"), new Word("acender", "allumer")), new RecentWordsWindow());
        Assertions.assertEquals(new Word("desligar", "éteindre"), dictionary.next());
        Assertions.assertEquals(new Word("acender", "allumer"), dictionary.next());
    }

    @Test
    void should_create_single_entry_when_word_equals_translation() {
        var storageHandler = new MemoryStorageHandler();
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());
        dictionary.load(List.of(new Word("volume", "volume")));

        Assertions.assertEquals(List.of(new Word("volume", "volume")), storageHandler.getWords());
    }

    @Test
    void should_throw_exception_when_no_eligible_words() {
        var dictionary = new Dictionary(new NextGenerator(), new MemoryStorageHandler(), new RecentWordsWindow());
        Assertions.assertThrows(NoSuchElementException.class, dictionary::next);
    }

    @Test
    void should_get_remaining_stats() {
        var dictionary = new Dictionary(new NextGenerator(), new MemoryStorageHandler(
                new Word("desligar", "éteindre", 3, new SmRepetition(LocalDateTime.now(), 1, 2.5f, 1)),
                new Word("acender", "allumer", 2, new SmRepetition(LocalDateTime.now(), 0, 2.5f, 1))
        ), new RecentWordsWindow());
        Assertions.assertEquals(new RemainingStats(1, 1), dictionary.remainingStats());
    }

}

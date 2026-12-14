package com.fgiannesini;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Stream;

class DictionaryTest {

    private static Word inverse(String wordToLearn, String translation) {
        return new Word(wordToLearn, translation, 0, SmRepetition.DEFAULT, false);
    }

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
    void should_update_the_example_of_an_existing_word_without_losing_its_progress() {
        var storageHandler = new MemoryStorageHandler(new Word("casa", "maison", 2, SmRepetition.DEFAULT));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());
        var example = new Example("A casa é azul.", "La maison est bleue.");

        dictionary.load(List.of(new Word("casa", "maison").withExample(example)));

        Assertions.assertEquals(List.of(
                new Word("casa", "maison", 2, SmRepetition.DEFAULT).withExample(example),
                new Word("casa", "maison").withExample(example).inverse()
        ), storageHandler.getWords());
    }

    @Test
    void should_keep_a_card_for_each_meaning_of_a_word() {
        var storageHandler = new MemoryStorageHandler();
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        dictionary.load(List.of(new Word("fungo", "champignon"), new Word("cogumelo", "champignon")));

        Assertions.assertEquals(List.of(
                new Word("fungo", "champignon"), inverse("champignon", "fungo"),
                new Word("cogumelo", "champignon"), inverse("champignon", "cogumelo")
        ), storageHandler.getWords());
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
    void should_check_and_store_the_updated_word() {
        var storageHandler = new MemoryStorageHandler(new Word("desligar", "éteindre"));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        var result = dictionary.check(0, "eteindre", false);

        Assertions.assertEquals(Matching.CLOSED, result.matching());
        Assertions.assertEquals(1, result.word().checkedCount());
        Assertions.assertEquals(result.word(), storageHandler.getUpdatedWord());
    }

    @Test
    void should_reset_learning_when_check_does_not_match() {
        var storageHandler = new MemoryStorageHandler(new Word("desligar", "éteindre", 2, SmRepetition.DEFAULT));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        var result = dictionary.check(0, "autre", false);

        Assertions.assertEquals(Matching.NOT_MATCHED, result.matching());
        Assertions.assertEquals(0, result.word().checkedCount());
    }

    @Test
    void should_not_store_anything_on_a_first_almost_matching_attempt() {
        var checkedTwice = new Word("desligar", "éteindre", 2, SmRepetition.DEFAULT);
        var storageHandler = new MemoryStorageHandler(checkedTwice);
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        var result = dictionary.check(0, "éteindr", false);

        Assertions.assertEquals(new CheckResult(Matching.ALMOST, checkedTwice), result);
        Assertions.assertNull(storageHandler.getUpdatedWord());
    }

    @Test
    void should_fail_a_second_almost_matching_attempt() {
        var storageHandler = new MemoryStorageHandler(new Word("desligar", "éteindre", 2, SmRepetition.DEFAULT));
        var dictionary = new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());

        var result = dictionary.check(0, "éteindr", true);

        Assertions.assertEquals(Matching.NOT_MATCHED, result.matching());
        Assertions.assertEquals(0, result.word().checkedCount());
        Assertions.assertEquals(result.word(), storageHandler.getUpdatedWord());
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

}

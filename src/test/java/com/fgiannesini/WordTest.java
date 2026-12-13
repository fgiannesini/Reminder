package com.fgiannesini;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

class WordTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "c'est à dire",
            "c'est à DIRE",
            "cestàdire",
            "c est à dire",
            "c est0à_dire",
            " c  est  à dire ",
    })
    void should_validate_french_if_input_has_mistakes(String input) {
        Word word = new Word("ou seja", "c'est à dire");
        Assertions.assertEquals(Matching.MATCHED, word.getMatching(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "c'est à di",
            "",
            " ",
            ",",
    })
    void should_not_validate_french_if_input_has_mistakes(String input) {
        Word word = new Word("ou seja", "c'est à dire");
        Assertions.assertEquals(Matching.NOT_MATCHED, word.getMatching(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "c'est à dare",
            "c'est à dir",
            "c'est à direz",
            "c'est à drie",
            "c est a dir",
    })
    void should_be_almost_matching_when_one_letter_is_wrong_missing_added_or_swapped(String input) {
        Word word = new Word("ou seja", "c'est à dire");
        Assertions.assertEquals(Matching.ALMOST, word.getMatching(input));
    }

    @Test
    void should_be_almost_matching_from_four_letters() {
        var fourLetterTranslation = new Word("chatte", "gata");
        Assertions.assertEquals(Matching.ALMOST, fourLetterTranslation.getMatching("gato"));
    }

    @Test
    void should_not_tolerate_a_wrong_letter_under_four_letters() {
        var threeLetterTranslation = new Word("soleil", "sol");
        Assertions.assertEquals(Matching.NOT_MATCHED, threeLetterTranslation.getMatching("sor"));
    }

    @Test
    void should_be_almost_matching_one_of_two_translations() {
        Word word = new Word("verificar", "confirmer, vérifier");
        Assertions.assertEquals(Matching.ALMOST, word.getMatching("verifer"));
    }

    @Test
    void should_be_closed_to_matching_french_if_input_has_accents() {
        Word word = new Word("ou seja", "c'est à dire");
        Assertions.assertEquals(Matching.CLOSED, word.getMatching("c est a dire"));
    }

    @Test
    void should_handle_two_translations() {
        Word word = new Word("conferir", "confirmer, vérifier");
        Assertions.assertEquals(Matching.MATCHED, word.getMatching("confirmer"));
        Assertions.assertEquals(Matching.MATCHED, word.getMatching("vérifier"));
        Assertions.assertEquals(Matching.MATCHED, word.getMatching("confirmer, vérifier"));
        Assertions.assertEquals(Matching.MATCHED, word.getMatching("vérifier, confirmer"));
    }

    // 0: learning phase, 2: graduation, 3: review phase
    @ParameterizedTest
    @ValueSource(ints = {0, 2, 3})
    void should_keep_a_french_word_french_after_an_answer(int checkedCount) {
        Word word = new Word("c'est à dire", "ou seja", checkedCount, SmRepetition.DEFAULT, false);
        Word actual = word.respond(Matching.MATCHED, LocalDateTime.now());
        Assertions.assertFalse(actual.wordToLearnPortuguese());
    }

    @Test
    void should_consider_the_translation_portuguese_when_spelled_the_same_in_both_languages() {
        Word word = new Word("volume", "volume");
        Assertions.assertTrue(word.translationPortuguese());
    }

    @Test
    void should_require_three_checks_to_be_learned() {
        Word word = new Word("ou seja", "c'est à dire");
        word = word.checked(5, LocalDateTime.now());
        word = word.checked(5, LocalDateTime.now());
        var learnedMoment = LocalDateTime.now();
        word = word.checked(5, learnedMoment);
        Assertions.assertEquals(learnedMoment.plusDays(1), word.smRepetition().nextReview());
    }

    @Test
    void should_be_in_learning_phase_when_not_checked() {
        Word word = new Word("ou seja", "c'est à dire", 0, new SmRepetition(null, 0, 2.5f, 1));
        Assertions.assertTrue(word.isLearningPhase());
    }

    @Test
    void should_not_be_in_learning_phase_when_checked_enough() {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(null, 0, 2.5f, 1));
        Assertions.assertFalse(word.isLearningPhase());
    }

    @Test
    void should_reset_in_learning_phase() {
        Word word = new Word("ou seja", "c'est à dire", 1, new SmRepetition(null, 0, 2.5f, 1));
        Word actual = word.reset();
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 0, new SmRepetition(null, 0, 2.5f, 1)), actual);
    }

    @Test
    void should_not_reset_in_review_phase() {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.now(), 1, 2.5f, 3));
        Word actual = word.reset();
        Assertions.assertSame(word, actual);
    }

    @Test
    void should_check_a_not_learned_word() {
        Word word = new Word("ou seja", "c'est à dire", 1, new SmRepetition(null, 0, 2.5f, 1));
        Word actual = word.checked(5, LocalDateTime.now());
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 2, new SmRepetition(null, 0, 2.5f, 1)), actual);
    }

    @Test
    void should_graduate_word_on_third_matched_check() {
        Word word = new Word("ou seja", "c'est à dire", 2, new SmRepetition(null, 0, 2.5f, 1));
        var learnedMoment = LocalDateTime.now();
        Word actual = word.checked(5, learnedMoment);
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 3, new SmRepetition(learnedMoment.plusDays(1), 1, 2.6f, 1)), actual);
    }

    @Test
    void should_graduate_word_on_third_closed_check_with_lower_ef() {
        Word word = new Word("ou seja", "c'est à dire", 2, new SmRepetition(null, 0, 2.5f, 1));
        var learnedMoment = LocalDateTime.now();
        Word actual = word.checked(3, learnedMoment);
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 3, new SmRepetition(learnedMoment.plusDays(1), 1, 2.36f, 1)), actual);
    }

    @Test
    void should_apply_sm2_interval_and_ease_factor_on_correct_review() {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.MIN, 2, 2.5f, 1));
        var learnedMoment = LocalDateTime.now();
        Word actual = word.checked(5, learnedMoment);
        int expectedInterval = 3;
        float expectedEaseFactor = 2.6f;
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 3, new SmRepetition(learnedMoment.plusDays(expectedInterval), 3, expectedEaseFactor, expectedInterval)), actual);
    }

    @Test
    void should_apply_six_day_interval_on_second_review() {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.MIN, 1, 2.5f, 1));
        var now = LocalDateTime.now();
        Word actual = word.checked(5, now);
        int expectedInterval = 6;
        float expectedEaseFactor = 2.6f;
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 3, new SmRepetition(now.plusDays(expectedInterval), 2, expectedEaseFactor, expectedInterval)), actual);
    }

    @Test
    void should_lower_ease_factor_on_closed_match_in_review() {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.MIN, 2, 2.5f, 1));
        var now = LocalDateTime.now();
        Word actual = word.checked(3, now);
        int expectedInterval = 3;
        float expectedEaseFactor = 2.36f;
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 3, new SmRepetition(now.plusDays(expectedInterval), 3, expectedEaseFactor, expectedInterval)), actual);
    }

    @Test
    void should_penalise_ease_factor_and_reset_repetitions_on_failure_in_review() {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.MIN, 2, 2.5f, 1));
        var now = LocalDateTime.now();
        Word actual = word.checked(0, now);
        float expectedEaseFactor = 2.3f;
        int expectedInterval = 1;
        Assertions.assertEquals(new Word("ou seja", "c'est à dire", 3, new SmRepetition(now.plusDays(expectedInterval), 0, expectedEaseFactor, expectedInterval)), actual);
    }

    @Test
    void should_respond_matched_increments_count_in_learning_phase() {
        Word word = new Word("ou seja", "c'est à dire", 1, new SmRepetition(null, 0, 2.5f, 1));
        Word actual = word.respond(Matching.MATCHED, LocalDateTime.now());
        Assertions.assertEquals(2, actual.checkedCount());
    }

    @Test
    void should_respond_closed_increments_count_in_learning_phase() {
        Word word = new Word("ou seja", "c'est à dire", 1, new SmRepetition(null, 0, 2.5f, 1));
        Word actual = word.respond(Matching.CLOSED, LocalDateTime.now());
        Assertions.assertEquals(2, actual.checkedCount());
    }

    @Test
    void should_respond_almost_resets_count_in_learning_phase() {
        var checkedOnce = new Word("desligar", "éteindre", 1, SmRepetition.DEFAULT);

        Word actual = checkedOnce.respond(Matching.ALMOST, LocalDateTime.now());

        Assertions.assertEquals(0, actual.checkedCount());
    }

    @Test
    void should_respond_not_matched_resets_count_in_learning_phase() {
        Word word = new Word("ou seja", "c'est à dire", 2, new SmRepetition(null, 0, 2.5f, 1));
        Word actual = word.respond(Matching.NOT_MATCHED, LocalDateTime.now());
        Assertions.assertEquals(0, actual.checkedCount());
    }

    @ParameterizedTest
    @CsvSource({
            "MATCHED, 2.6",
            "CLOSED, 2.36",
    })
    void should_grade_the_answer_according_to_its_matching_in_review_phase(Matching matching, float expectedEaseFactor) {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.MIN, 2, 2.5f, 1));
        Word actual = word.respond(matching, LocalDateTime.now());
        Assertions.assertEquals(expectedEaseFactor, actual.smRepetition().easeFactor(), 0.001f);
    }

    @Test
    void should_respond_not_matched_applies_sm2_failure_in_review_phase() {
        Word word = new Word("ou seja", "c'est à dire", 3, new SmRepetition(LocalDateTime.MIN, 1, 2.5f, 1));
        var now = LocalDateTime.now();
        Word actual = word.respond(Matching.NOT_MATCHED, now);
        Assertions.assertEquals(0, actual.smRepetition().repetitions());
        Assertions.assertEquals(now.plusDays(1), actual.smRepetition().nextReview());
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0, 1, LEARNING, 0, 3, 0",
            "2, 0, 1, LEARNING, 2, 3, 0",
            "3, 0, 1, REVIEW, 0, 8, 1",
            "3, 7, 40, REVIEW, 7, 8, 40",
            "3, 8, 90, MASTERED, 8, 8, 90"
    })
    void should_describe_its_progress(int checkedCount, int repetitions, int intervalDays,
                                      Progress.Phase phase, int step, int total, int expectedIntervalDays) {
        var word = new Word("ou seja", "c'est à dire", checkedCount,
                new SmRepetition(null, repetitions, 2.5f, intervalDays));

        Assertions.assertEquals(new Progress(phase, step, total, expectedIntervalDays), word.progress());
    }
}

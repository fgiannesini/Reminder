package com.fgiannesini.web;

import com.fgiannesini.original.OriginalDictionary;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Set;

// The integration tests replace this bean by a small test file: this is the only check of the real dictionary.csv
class RealDictionaryTest {

    private static OriginalDictionary realDictionary() throws IOException {
        return new SpringMain.ReminderConfiguration().originalDictionary();
    }

    @Test
    void should_load_every_line_of_the_dictionary_shipped_with_the_application() throws IOException {
        var words = realDictionary().load();

        Assertions.assertFalse(words.isEmpty());
    }

    @Test
    void should_have_no_context_in_parentheses() throws IOException {
        var words = realDictionary().load();

        var withParentheses = words.stream()
                .filter(word -> (word.wordToLearn() + word.translation()).contains("("))
                .toList();

        Assertions.assertEquals(List.of(), withParentheses);
    }

    @Test
    void should_tell_apart_with_examples_the_cards_sharing_a_word() throws IOException {
        var words = realDictionary().load();

        var ambiguous = realDictionary().findDuplicates(words).keySet();

        Assertions.assertEquals(Set.of(), ambiguous);
    }
}

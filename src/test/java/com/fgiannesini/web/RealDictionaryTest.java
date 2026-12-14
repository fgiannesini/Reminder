package com.fgiannesini.web;

import com.fgiannesini.Example;
import com.fgiannesini.Word;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// The integration tests replace this bean by a small test file: this is the only check of the real dictionary.csv
class RealDictionaryTest {

    @Test
    void should_load_every_line_of_the_dictionary_shipped_with_the_application() throws IOException {
        var words = new SpringMain.ReminderConfiguration().originalDictionary().load();

        Assertions.assertFalse(words.isEmpty());
    }

    @Test
    void should_have_no_context_in_parentheses() throws IOException {
        var words = new SpringMain.ReminderConfiguration().originalDictionary().load();

        var withParentheses = words.stream()
                .filter(word -> (word.wordToLearn() + word.translation()).contains("("))
                .toList();

        Assertions.assertEquals(List.of(), withParentheses);
    }

    @Test
    void should_tell_apart_with_examples_the_cards_sharing_a_word() throws IOException {
        var words = new SpringMain.ReminderConfiguration().originalDictionary().load();

        var ambiguous = words.stream()
                .flatMap(word -> Stream.of(word, word.inverse()))
                .collect(Collectors.groupingBy(Word::wordToLearn))
                .values().stream()
                .filter(cards -> cards.stream().map(Word::translation).distinct().count() > 1)
                .filter(cards -> cards.stream().anyMatch(card -> card.example().equals(Example.NONE)))
                .map(cards -> cards.getFirst().wordToLearn())
                .toList();

        Assertions.assertEquals(List.of(), ambiguous);
    }
}

package com.fgiannesini.original;

import com.fgiannesini.Example;
import com.fgiannesini.Word;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class OriginalDictionaryTest {

    @TempDir
    Path tempDir;

    @Test
    void should_load_from_resource_file() throws IOException {
        var dict = new OriginalDictionary(ClassLoader.getSystemResource("dictionary-for-test.csv"));
        List<Word> wordList = dict.load();

        var expected = List.of(
                new Word("ao inves, em vez de", "au lieu de"),
                new Word("ou seja", "c'est à dire")
                        .withExample(new Example("Ou seja, está feito.", "C'est à dire, c'est fait."))
        );

        Assertions.assertEquals(expected, wordList);
    }

    @Test
    void should_load_the_same_words_each_time() throws IOException {
        var dict = new OriginalDictionary(ClassLoader.getSystemResource("dictionary-for-test.csv"));

        Assertions.assertEquals(dict.load(), dict.load());
    }

    @Test
    void should_throw_an_exception_if_translation_is_missing() throws IOException {
        var dict = csv("porém, pourtant");
        var exception = Assertions.assertThrows(IllegalWordFormatException.class, dict::load);
        Assertions.assertEquals("word: porém, pourtant | translation:null", exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {";c'est à dire", "ou seja;", " ;c'est à dire", "ou seja; "})
    void should_throw_an_exception_if_word_or_translation_is_empty(String line) throws IOException {
        var dict = csv(line);
        Assertions.assertThrows(IllegalWordFormatException.class, dict::load);
    }

    @Test
    void should_load_the_example_and_swap_it_for_the_inverse_word() throws IOException {
        var word = csv("fungo;champignon;Um fungo.;Un champignon.").load().getFirst();

        Assertions.assertEquals(new Example("Um fungo.", "Un champignon."), word.example());
        Assertions.assertEquals(new Example("Un champignon.", "Um fungo."), word.inverse().example());
    }

    @ParameterizedTest
    @ValueSource(strings = {"fungo;champignon", "fungo;champignon;;"})
    void should_have_no_example_when_the_line_has_none(String line) throws IOException {
        Assertions.assertEquals(Example.NONE, csv(line).load().getFirst().example());
    }

    @ParameterizedTest
    @ValueSource(strings = {"fungo;champignon;Um fungo.", "fungo;champignon;;Un champignon."})
    void should_throw_an_exception_if_only_one_sentence_is_given(String line) throws IOException {
        var dict = csv(line);
        Assertions.assertThrows(IllegalWordFormatException.class, dict::load);
    }

    private OriginalDictionary csv(String content) throws IOException {
        var file = Files.writeString(tempDir.resolve("dictionary.csv"), content, StandardCharsets.UTF_8);
        return new OriginalDictionary(file.toUri().toURL());
    }

    @Nested
    class FindDuplicates {

        private final OriginalDictionary originalDictionary = new OriginalDictionary(null);

        @Test
        void should_find_no_duplicates_when_words_are_unique() {
            var words = List.of(
                    new Word("barulho", "bruit"),
                    new Word("tempo", "temps")
            );
            Assertions.assertTrue(originalDictionary.findDuplicates(words).isEmpty());
        }

        @Test
        void should_detect_same_wordToLearn() {
            var wordA = new Word("superar", "vaincre");
            var wordB = new Word("superar", "surmonter");
            var duplicates = originalDictionary.findDuplicates(List.of(wordA, wordB));
            Assertions.assertEquals(List.of(wordA, wordB), duplicates.get("superar"));
        }

        @Test
        void should_detect_same_translation() {
            var wordA = new Word("barulho", "bruit");
            var wordB = new Word("ruído", "bruit");
            var duplicates = originalDictionary.findDuplicates(List.of(wordA, wordB));
            Assertions.assertEquals(List.of(wordA, wordB), duplicates.get("bruit"));
        }

        @Test
        void should_detect_cross_direction_conflict() {
            var wordA = new Word("surmonter", "overcome");
            var wordB = new Word("superar", "surmonter");
            var duplicates = originalDictionary.findDuplicates(List.of(wordA, wordB));
            Assertions.assertEquals(List.of(wordA, wordB), duplicates.get("surmonter"));
        }

        @Test
        void should_not_report_a_shared_word_told_apart_by_examples() {
            var words = List.of(
                    new Word("fungo", "champignon").withExample(new Example("Um fungo.", "Un champignon.")),
                    new Word("cogumelo", "champignon").withExample(new Example("Um cogumelo.", "Un champignon."))
            );
            Assertions.assertTrue(originalDictionary.findDuplicates(words).isEmpty());
        }

        @Test
        void should_not_detect_as_duplicate_when_only_translation_component_overlaps() {
            var wordA = new Word("acender", "allumer, (un feu)");
            var wordB = new Word("éclairer", "allumer");
            Assertions.assertTrue(originalDictionary.findDuplicates(List.of(wordA, wordB)).isEmpty());
        }

        @Test
        void should_not_detect_as_duplicate_when_word_equals_translation() {
            var word = new Word("internet", "internet");
            Assertions.assertTrue(originalDictionary.findDuplicates(List.of(word)).isEmpty());
        }
    }
}

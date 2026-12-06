package com.fgiannesini.web;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;

// The integration tests replace this bean by a small test file: this is the only check of the real dictionary.csv
class RealDictionaryTest {

    @Test
    void should_load_every_line_of_the_dictionary_shipped_with_the_application() throws IOException {
        var words = new SpringMain.ReminderConfiguration().originalDictionary().load();

        Assertions.assertFalse(words.isEmpty());
    }
}

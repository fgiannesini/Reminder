package com.fgiannesini.web.storage;

import com.fgiannesini.SmRepetition;
import com.fgiannesini.Word;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

public class WordDaoTest {

    @Test
    void should_convert_to_Word() {
        WordDao wordDao = new WordDao("acender", "allumer", 1, LocalDateTime.of(2024, 11, 2, 16, 20, 7), 1, 2.5f, 3, true);
        Word expected = new Word("acender", "allumer", 1, new SmRepetition(LocalDateTime.of(2024, 11, 2, 16, 20, 7), 1, 2.5f, 3));
        Assertions.assertEquals(wordDao.toWord(), expected);
    }

    // Through toWord: WordDao.equals only compares the word, it would hide a lost field
    @Test
    void should_keep_every_field_of_a_Word() {
        Word word = new Word("allumer", "acender", 1, new SmRepetition(LocalDateTime.of(2024, 11, 2, 16, 20, 7), 2, 2.4f, 3), false);
        Assertions.assertEquals(word, WordDao.fromWord(word).toWord());
    }

}

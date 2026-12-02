package com.fgiannesini;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class RecentWordsWindowTest {

    @Test
    void should_contain_added_word() {
        var window = new RecentWordsWindow();
        window.add("desligar");
        assertTrue(window.getWordsForExclusion().contains("desligar"));
    }

    @Test
    void should_not_contain_word_not_added() {
        var window = new RecentWordsWindow();
        window.add("desligar");
        assertFalse(window.getWordsForExclusion().contains("acender"));
    }

    @Test
    void should_evict_oldest_word_after_window_size() {
        var window = new RecentWordsWindow();
        window.add("evicted");
        for (int i = 0; i < RecentWordsWindow.WINDOW_SIZE; i++) window.add("word" + i);
        assertFalse(window.getWordsForExclusion().contains("evicted"));
    }

    @Test
    void should_keep_word_within_window_size() {
        var window = new RecentWordsWindow();
        window.add("kept");
        for (int i = 0; i < RecentWordsWindow.WINDOW_SIZE - 1; i++) window.add("word" + i);
        assertTrue(window.getWordsForExclusion().contains("kept"));
    }

    @Test
    void should_return_empty_list_when_no_words_added() {
        var window = new RecentWordsWindow();
        assertEquals(List.of(), window.getWordsForExclusion());
    }

    @Test
    void should_return_recent_words_for_exclusion() {
        var window = new RecentWordsWindow();
        window.add("desligar");
        window.add("acender");
        assertEquals(List.of("desligar", "acender"), window.getWordsForExclusion());
    }

    @Test
    void should_stay_bounded_when_used_concurrently() throws Exception {
        var window = new RecentWordsWindow();
        int threads = 8;
        try (var executor = Executors.newFixedThreadPool(threads)) {
            var tasks = IntStream.range(0, threads)
                    .<Callable<Void>>mapToObj(t -> () -> {
                        for (int i = 0; i < 1_000; i++) {
                            window.add("word-" + t + "-" + i);
                            window.getWordsForExclusion();
                        }
                        return null;
                    })
                    .toList();
            for (var future : executor.invokeAll(tasks)) {
                future.get();
            }
        }
        assertEquals(RecentWordsWindow.WINDOW_SIZE, window.getWordsForExclusion().size());
    }
}

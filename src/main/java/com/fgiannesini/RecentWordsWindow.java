package com.fgiannesini;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

/**
 * Sliding window of the most recently seen words. Shared by all HTTP requests, hence the synchronization.
 */
public class RecentWordsWindow {
    static final int WINDOW_SIZE = 50;
    private final Deque<String> recentWords = new ArrayDeque<>();

    public synchronized void add(String word) {
        recentWords.addLast(word);
        if (recentWords.size() > WINDOW_SIZE) recentWords.removeFirst();
    }

    public synchronized Collection<String> getWordsForExclusion() {
        return List.copyOf(recentWords);
    }
}

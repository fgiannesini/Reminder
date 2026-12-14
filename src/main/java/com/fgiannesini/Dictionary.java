package com.fgiannesini;

import com.fgiannesini.storage.StorageHandler;
import com.fgiannesini.storage.WordKey;

import java.time.LocalDateTime;
import java.util.*;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

public final class Dictionary {
    private static final int SELECTION_WINDOW = 5;

    private final RandomGenerator randomProvider;
    private final StorageHandler storageHandler;
    private final RecentWordsWindow recentWordsWindow;

    public Dictionary(RandomGenerator randomProvider, StorageHandler storageHandler, RecentWordsWindow recentWordsWindow) {
        this.randomProvider = randomProvider;
        this.storageHandler = storageHandler;
        this.recentWordsWindow = recentWordsWindow;
    }

    private static List<Word> addDuplicates(List<Word> words) {
        return words.stream()
                .flatMap(word -> word.wordToLearn().equals(word.translation())
                        ? Stream.of(word)
                        : Stream.of(word, word.inverse()))
                .toList();
    }

    public void load(List<Word> originalWords) {
        var missingWords = new LinkedHashMap<WordKey, Word>();
        addDuplicates(originalWords)
                .forEach(word -> missingWords.put(new WordKey(word.wordToLearn(), word.translation()), word));
        var cardsToRemove = new ArrayList<Long>();
        var examplesToUpdate = new HashMap<Long, Example>();
        for (var card : storageHandler.loadCards()) {
            var word = missingWords.remove(card.key());
            if (word == null) {
                cardsToRemove.add(card.id());
            } else if (!word.example().equals(card.example())) {
                examplesToUpdate.put(card.id(), word.example());
            }
        }
        storageHandler.delete(cardsToRemove);
        storageHandler.updateExamples(examplesToUpdate);
        storageHandler.save(List.copyOf(missingWords.values()));
    }

    public Word next() {
        var now = LocalDateTime.now();
        var candidates = storageHandler.getNextWords(SELECTION_WINDOW, now, recentWordsWindow.getWordsForExclusion());
        if (candidates.isEmpty()) {
            candidates = storageHandler.getNextWords(SELECTION_WINDOW, now, List.of());
        }
        if (candidates.isEmpty()) {
            throw new NoSuchElementException("No eligible words available");
        }
        var word = candidates.get(randomProvider.nextInt(candidates.size()));
        recentWordsWindow.add(word.wordToLearn());
        return word;
    }

    public CheckResult check(long id, String proposedTranslation, boolean secondAttempt) {
        var word = storageHandler.find(id);
        var matching = word.getMatching(proposedTranslation);
        if (matching == Matching.ALMOST) {
            if (!secondAttempt) return new CheckResult(matching, word);
            matching = Matching.NOT_MATCHED;
        }
        var updatedWord = word.respond(matching, LocalDateTime.now());
        storageHandler.update(updatedWord);
        return new CheckResult(matching, updatedWord);
    }

    public RemainingStats remainingStats() {
        return new RemainingStats(
                storageHandler.getRemainingWordsCountToLearn(),
                storageHandler.getRemainingWordsCountToConfirm()
        );
    }
}

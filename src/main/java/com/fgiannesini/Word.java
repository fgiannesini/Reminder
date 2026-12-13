package com.fgiannesini;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.regex.Pattern;

public record Word(String wordToLearn, String translation, int checkedCount, SmRepetition smRepetition,
                   boolean wordToLearnPortuguese) {

    private static final int REPETITION_LIMIT_TO_LEARN = 3;
    // Under this length, one wrong letter too often makes another word
    private static final int MIN_LENGTH_TO_TOLERATE_A_TYPO = 4;
    private static final Pattern NON_LETTER = Pattern.compile("[^\\p{L}]");
    private static final Pattern ACCENT_MARK = Pattern.compile("\\p{M}");

    public Word(String word, String translation) {
        this(word, translation, 0, SmRepetition.DEFAULT);
    }

    public Word(String word, String translation, int checkedCount, SmRepetition smRepetition) {
        this(word, translation, checkedCount, smRepetition, true);
    }

    // One side of a pair is Portuguese, except for words spelled the same in both languages
    public boolean translationPortuguese() {
        return !wordToLearnPortuguese || wordToLearn.equals(translation);
    }

    public Word inverse() {
        return new Word(translation, wordToLearn, 0, SmRepetition.DEFAULT, !wordToLearnPortuguese);
    }

    private static String cleanPunctuationAndSpaces(String string) {
        return NON_LETTER.matcher(string.toLowerCase()).replaceAll("");
    }

    // One letter replaced, missing or added, or two neighbours swapped. Expects two different strings.
    private static boolean isOneTypoAway(String input, String expected) {
        if (Math.abs(input.length() - expected.length()) > 1) return false;
        int shorterLength = Math.min(input.length(), expected.length());
        int i = 0;
        while (i < shorterLength && input.charAt(i) == expected.charAt(i)) i++;
        if (input.length() > expected.length()) return input.substring(i + 1).equals(expected.substring(i));
        if (input.length() < expected.length()) return input.substring(i).equals(expected.substring(i + 1));
        boolean replaced = input.substring(i + 1).equals(expected.substring(i + 1));
        boolean swapped = i + 1 < shorterLength
                && input.charAt(i) == expected.charAt(i + 1)
                && input.charAt(i + 1) == expected.charAt(i)
                && input.substring(i + 2).equals(expected.substring(i + 2));
        return replaced || swapped;
    }

    private static String cleanAccents(String toClean) {
        return ACCENT_MARK.matcher(Normalizer.normalize(toClean, Normalizer.Form.NFKD)).replaceAll("");
    }

    public Matching getMatching(String input) {
        String[] splitTranslations = translation.split(",");
        String[] inputs = input.split(",");
        var matchings = Arrays.stream(splitTranslations)
                .flatMap(translationToCheck ->
                        Arrays.stream(inputs)
                                .map(inputToCheck -> getMatching(translationToCheck, inputToCheck))
                ).toList();
        return Matching.from(matchings);
    }

    private Matching getMatching(String wordToCheck, String inputToCheck) {
        String cleanedWord = cleanPunctuationAndSpaces(wordToCheck);
        String cleanedInput = cleanPunctuationAndSpaces(inputToCheck);
        if (cleanedInput.equals(cleanedWord)) return Matching.MATCHED;
        String plainWord = cleanAccents(cleanedWord);
        String plainInput = cleanAccents(cleanedInput);
        if (plainInput.equals(plainWord)) return Matching.CLOSED;
        if (plainWord.length() >= MIN_LENGTH_TO_TOLERATE_A_TYPO && isOneTypoAway(plainInput, plainWord)) {
            return Matching.ALMOST;
        }
        return Matching.NOT_MATCHED;
    }

    public boolean isLearningPhase() {
        return checkedCount < REPETITION_LIMIT_TO_LEARN;
    }

    public Progress progress() {
        if (isLearningPhase()) {
            return new Progress(Progress.Phase.LEARNING, checkedCount, REPETITION_LIMIT_TO_LEARN, 0);
        }
        var phase = smRepetition.repetitions() < SmRepetition.MASTERY_REPETITIONS
                ? Progress.Phase.REVIEW
                : Progress.Phase.MASTERED;
        return new Progress(phase, smRepetition.repetitions(), SmRepetition.MASTERY_REPETITIONS,
                smRepetition.intervalDays());
    }

    public Word reset() {
        if (isLearningPhase()) {
            return withCheckedCount(0);
        }
        return this;
    }

    public Word checked(int quality, LocalDateTime now) {
        if (!isLearningPhase()) return applySm(quality, now);
        var checkedWord = withCheckedCount(checkedCount + 1);
        // Graduation: the last learning answer starts the SM-2 schedule
        return checkedWord.isLearningPhase() ? checkedWord : checkedWord.applySm(quality, now);
    }

    private Word applySm(int quality, LocalDateTime now) {
        return withSmRepetition(smRepetition.apply(quality, now));
    }

    private Word withCheckedCount(int newCheckedCount) {
        return new Word(wordToLearn, translation, newCheckedCount, smRepetition, wordToLearnPortuguese);
    }

    private Word withSmRepetition(SmRepetition newSmRepetition) {
        return new Word(wordToLearn, translation, checkedCount, newSmRepetition, wordToLearnPortuguese);
    }

    public Word respond(Matching matching, LocalDateTime now) {
        if (matching.quality() < SmRepetition.PASSING_QUALITY && isLearningPhase()) return reset();
        return checked(matching.quality(), now);
    }

}

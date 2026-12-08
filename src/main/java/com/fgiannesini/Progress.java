package com.fgiannesini;

/**
 * Where a word stands: its phase, the steps done out of the steps of that phase, and the days between the last answer
 * and the next review (0 while there is no schedule).
 */
public record Progress(Phase phase, int step, int total, int intervalDays) {

    public enum Phase {LEARNING, REVIEW, MASTERED}
}

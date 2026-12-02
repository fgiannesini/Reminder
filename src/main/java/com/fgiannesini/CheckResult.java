package com.fgiannesini;

/**
 * Outcome of a translation attempt: how the input matched, and the word once its learning state was updated.
 */
public record CheckResult(Matching matching, Word word) {
}

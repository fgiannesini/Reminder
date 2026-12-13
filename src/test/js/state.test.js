import {describe, expect, it} from 'vitest';
import {
    feedbackClass,
    formatCountToConfirm,
    formatCountToLearn,
    progressMessage,
} from '../../main/resources/static/js/state.js';

describe('feedbackClass', () => {
    it.each([
        ['MATCHED', 'matched'],
        ['CLOSED', 'closed'],
        ['NOT_MATCHED', 'not-matched'],
        ['ALMOST', 'almost'],
    ])('maps %s to %s', (matching, expected) => {
        expect(feedbackClass(matching)).toBe(expected);
    });

    it('returns null for an unknown value', () => {
        expect(feedbackClass('WHATEVER')).toBeNull();
    });
});

describe('formatting', () => {
    it.each([
        [0, '0 à apprendre'],
        [1, '1 à apprendre'],
        [2, '2 à apprendre'],
    ])('formats %i words to learn', (count, expected) => {
        expect(formatCountToLearn(count)).toBe(expected);
    });

    it.each([
        [1, '1 en maîtrise'],
        [5, '5 en maîtrise'],
    ])('formats %i words to confirm', (count, expected) => {
        expect(formatCountToConfirm(count)).toBe(expected);
    });
});

describe('progressMessage', () => {
    const learning = (step) => ({phase: 'LEARNING', step, total: 3, intervalDays: 0});
    const review = (step, intervalDays) => ({phase: 'REVIEW', step, total: 8, intervalDays});
    const mastered = {phase: 'MASTERED', step: 8, total: 8, intervalDays: 90};

    it.each([
        [learning(0), 'MATCHED', learning(1), 'Encore 2 bonnes réponses'],
        [learning(1), 'CLOSED', learning(2), 'Encore 1 bonne réponse'],
        [learning(2), 'NOT_MATCHED', learning(0), 'Retour au début'],
        [learning(0), 'NOT_MATCHED', learning(0), 'Encore 3 bonnes réponses'],
        [learning(2), 'MATCHED', review(1, 1), 'Appris ! Prochaine révision demain'],
        [review(2, 6), 'MATCHED', review(3, 15), 'Prochaine révision dans 15 jours'],
        [review(0, 1), 'MATCHED', review(1, 1), 'Prochaine révision demain'],
        [review(3, 15), 'NOT_MATCHED', review(0, 1), 'Progression remise à zéro, à revoir demain'],
        [review(7, 40), 'MATCHED', mastered, 'Maîtrisé 🎉'],
    ])('describes %o answered %s', (before, matching, after, expected) => {
        expect(progressMessage(before, matching, after)).toBe(expected);
    });
});

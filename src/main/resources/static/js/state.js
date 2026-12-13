const FEEDBACK_CLASSES = {
    MATCHED: 'matched',
    NOT_MATCHED: 'not-matched',
    CLOSED: 'closed',
    ALMOST: 'almost',
};

export const ALL_FEEDBACK_CLASSES = Object.values(FEEDBACK_CLASSES);

export const feedbackClass = (matching) => FEEDBACK_CLASSES[matching] ?? null;

export const RETRY_MESSAGE = 'Presque, vérifiez l’orthographe';

const PHASE_LABELS = {
    LEARNING: 'Apprentissage',
    REVIEW: 'Révision',
    MASTERED: 'Maîtrisé',
};

export const phaseLabel = (phase) => PHASE_LABELS[phase];

const formatDelay = (days) => days === 1 ? 'demain' : `dans ${days} jours`;

const formatRemainingAnswers = (count) => `Encore ${count} bonne${count > 1 ? 's réponses' : ' réponse'}`;

// What the answer changed, from the progress before and after it
export const progressMessage = (before, matching, after) => {
    const failed = matching === 'NOT_MATCHED';
    if (after.phase === 'MASTERED') return 'Maîtrisé 🎉';
    if (after.phase === 'LEARNING') {
        return failed && before.step > 0 ? 'Retour au début' : formatRemainingAnswers(after.total - after.step);
    }
    const delay = formatDelay(after.intervalDays);
    if (before.phase === 'LEARNING') return `Appris ! Prochaine révision ${delay}`;
    if (failed) return `Progression remise à zéro, à revoir ${delay}`;
    return `Prochaine révision ${delay}`;
};

export const formatCountToLearn = (count) => `${count} à apprendre`;

export const formatCountToConfirm = (count) => `${count} en maîtrise`;

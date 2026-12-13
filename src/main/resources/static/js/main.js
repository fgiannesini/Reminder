import {createApi} from './api.js';
import {createSpeaker} from './speech.js';
import {progressMessage} from './state.js';
import {applySystemTheme} from './theme.js';
import {createView} from './view.js';

applySystemTheme();

const api = createApi();
const view = createView();
const speaker = createSpeaker();
let currentProgress;
let secondAttempt = false;

const refreshRemaining = async () => {
    try {
        view.setStats(await api.fetchRemaining());
    } catch (error) {
        view.showError(error.message);
    }
};

const loadNextWord = async () => {
    view.clearError();
    view.setNextLoading(true);
    try {
        const {value, portuguese, progress} = await api.fetchNextWord();
        currentProgress = progress;
        secondAttempt = false;
        view.showWord(value, portuguese, progress);
        if (portuguese) speaker.speak(value);
    } catch (error) {
        view.showError(error.message);
    } finally {
        view.setNextLoading(false);
    }
};

const submitTranslation = async () => {
    view.clearError();
    view.setSubmitLoading(true);
    const proposedTranslation = view.getProposedTranslation();
    view.setInputDisabled(true);
    let retry = false;
    try {
        const result = await api.checkTranslation(view.getWord(), proposedTranslation, secondAttempt);
        retry = result.matching === 'ALMOST';
        secondAttempt = retry;
        if (retry) {
            view.showRetry();
            return;
        }
        view.showFeedback(result, progressMessage(currentProgress, result.matching, result.progress));
        currentProgress = result.progress;
        if (result.translationPortuguese) speaker.speak(result.realTranslation);
        void refreshRemaining();
    } catch (error) {
        view.showError(error.message);
    } finally {
        view.setSubmitLoading(false);
        view.setInputDisabled(false);
        // Only once enabled again: disabling the input took its focus away
        if (retry) view.focusInput();
    }
};

if (speaker.isSupported) {
    view.enableSpeech();
    view.onSpeakWord(() => speaker.speak(view.getWord()));
    view.onSpeakTranslation(() => speaker.speak(view.getRealTranslation()));
}

view.onSubmit(submitTranslation);
view.onNext(loadNextWord);
view.onEnterOutsideInput(() => {
    if (!view.isNextEnabled() || !view.isAnswerChecked()) return false;
    loadNextWord();
    return true;
});

// The placeholder is only shown on start, later refreshes replace the counts in place
view.setStatsLoading();
await Promise.all([refreshRemaining(), loadNextWord()]);

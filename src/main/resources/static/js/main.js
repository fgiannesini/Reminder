import {createApi} from './api.js';
import {createSpeaker} from './speech.js';
import {applySystemTheme} from './theme.js';
import {createView} from './view.js';

applySystemTheme();

const api = createApi();
const view = createView();
const speaker = createSpeaker();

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
        const {value, portuguese} = await api.fetchNextWord();
        view.showWord(value, portuguese);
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
    try {
        const result = await api.checkTranslation(view.getWord(), proposedTranslation);
        view.showFeedback(result);
        if (result.translationPortuguese) speaker.speak(result.realTranslation);
        void refreshRemaining();
    } catch (error) {
        view.showError(error.message);
    } finally {
        view.setSubmitLoading(false);
        view.setInputDisabled(false);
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
    if (!view.isNextEnabled() || !view.isFeedbackVisible()) return false;
    loadNextWord();
    return true;
});

// The placeholder is only shown on start, later refreshes replace the counts in place
view.setStatsLoading();
await Promise.all([refreshRemaining(), loadNextWord()]);

import {
    ALL_FEEDBACK_CLASSES,
    feedbackClass,
    formatCountToConfirm,
    formatCountToLearn,
    phaseLabel,
    RETRY_MESSAGE,
} from './state.js';

export const createView = (doc = document) => {
    const byId = (id) => doc.getElementById(id);
    const el = {
        error: byId('error-span'),
        countToLearn: byId('remaining-words-count-to-learn-span'),
        countToConfirm: byId('remaining-words-count-to-confirm-span'),
        word: byId('word-to-learn-span'),
        wordExample: byId('word-example'),
        translationExample: byId('translation-example'),
        input: byId('translation-input'),
        submit: byId('submit-button'),
        next: byId('next-button'),
        feedback: byId('result-feedback'),
        realTranslation: byId('real-translation-span'),
        progress: byId('word-progress'),
        progressLabel: byId('word-progress-label'),
        progressBar: byId('word-progress-bar'),
        progressCount: byId('word-progress-count'),
        progressMessage: byId('progress-message'),
        speakWord: byId('speak-word-button'),
        speakTranslation: byId('speak-translation-button'),
        speakWordExample: byId('speak-word-example-button'),
        speakTranslationExample: byId('speak-translation-example-button'),
    };

    // Speak buttons stay hidden unless speech is enabled (see onSpeak) and the text is Portuguese
    let speechEnabled = false;
    const setSpeakVisible = (button, visible) => {
        button.hidden = !(speechEnabled && visible);
    };

    const showExample = (element, button, sentence, portuguese) => {
        element.textContent = sentence ?? '';
        element.parentElement.hidden = !sentence;
        setSpeakVisible(button, portuguese && Boolean(sentence));
    };

    // A single action button is shown at a time: "Valider" while answering, "Suivant" once checked
    const setStep = (checked) => {
        el.submit.hidden = checked;
        el.next.hidden = !checked;
    };

    const hideFeedback = () => {
        setStep(false);
        el.feedback.style.visibility = 'hidden';
        el.feedback.classList.remove(...ALL_FEEDBACK_CLASSES);
        el.speakTranslation.hidden = true;
        el.speakTranslationExample.hidden = true;
    };

    const showPanel = ({matching, title, message, example, portuguese}) => {
        setSpeakVisible(el.speakTranslation, portuguese);
        showExample(el.translationExample, el.speakTranslationExample, example, portuguese);
        el.feedback.style.visibility = 'visible';
        el.feedback.classList.remove(...ALL_FEEDBACK_CLASSES);
        const cssClass = feedbackClass(matching);
        if (cssClass) el.feedback.classList.add(cssClass);
        el.realTranslation.textContent = title;
        el.progressMessage.textContent = message;
        if (el.feedback.getBoundingClientRect().bottom > window.innerHeight) {
            el.feedback.scrollIntoView({behavior: 'smooth', block: 'nearest'});
        }
    };

    const showProgress = ({phase, step, total}) => {
        const label = phaseLabel(phase);
        el.progressLabel.textContent = label;
        el.progressBar.max = total;
        el.progressBar.value = step;
        el.progressBar.setAttribute('aria-label', label);
        el.progressCount.textContent = `${step}/${total}`;
        el.progress.style.visibility = 'visible';
    };

    return {
        showError: (text) => {
            el.error.style.display = 'block';
            el.error.textContent = text;
        },
        clearError: () => {
            el.error.style.display = 'none';
            el.error.textContent = '';
        },

        setStatsLoading: () => {
            el.countToLearn.textContent = '…';
            el.countToConfirm.textContent = '…';
        },
        setStats: ({countToLearn, countToConfirm}) => {
            el.countToLearn.textContent = formatCountToLearn(countToLearn);
            el.countToConfirm.textContent = formatCountToConfirm(countToConfirm);
        },

        showWord: (word, portuguese, progress, example) => {
            el.word.textContent = word;
            showProgress(progress);
            setSpeakVisible(el.speakWord, portuguese);
            showExample(el.wordExample, el.speakWordExample, example, portuguese);
            hideFeedback();
            el.input.value = '';
            el.input.focus();
        },

        getProposedTranslation: () => el.input.value,
        setInputDisabled: (disabled) => {
            el.input.disabled = disabled;
        },

        setSubmitLoading: (loading) => el.submit.classList.toggle('loading', loading),
        setNextLoading: (loading) => {
            el.next.classList.toggle('loading', loading);
            el.next.disabled = loading;
        },

        focusInput: () => el.input.focus(),
        showRetry: () => {
            setStep(false);
            showPanel({matching: 'ALMOST', title: RETRY_MESSAGE, message: ''});
        },
        showFeedback: ({matching, realTranslation, translationPortuguese, progress, translationExample}, message) => {
            showProgress(progress);
            setStep(true);
            showPanel({
                matching,
                title: realTranslation,
                message,
                example: translationExample,
                portuguese: translationPortuguese,
            });
            el.next.focus();
        },

        onSubmit: (handler) => {
            el.submit.addEventListener('click', handler);
            el.input.addEventListener('keydown', (event) => {
                if (event.key === 'Enter') {
                    event.preventDefault();
                    handler();
                }
            });
        },
        // Enter also presses "Suivant", except from the input where it submits
        onNext: (handler) => {
            el.next.addEventListener('click', handler);
            doc.addEventListener('keydown', (event) => {
                if (event.key !== 'Enter' || el.input === doc.activeElement) return;
                if (el.next.hidden || el.next.disabled) return;
                event.preventDefault();
                handler();
            });
        },
        onSpeak: (speak) => {
            speechEnabled = true;
            [
                [el.speakWord, el.word],
                [el.speakTranslation, el.realTranslation],
                [el.speakWordExample, el.wordExample],
                [el.speakTranslationExample, el.translationExample],
            ].forEach(([button, text]) => button.addEventListener('click', () => speak(text.textContent)));
        },
    };
};

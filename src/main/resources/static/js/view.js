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

    // Speak buttons stay hidden unless speech is enabled (see enableSpeech) and the text is Portuguese
    let speechEnabled = false;
    const setSpeakVisible = (button, visible) => {
        button.hidden = !(speechEnabled && visible);
    };

    const setExample = (element, sentence) => {
        if (sentence) element.textContent = sentence;
        element.parentElement.hidden = !sentence;
    };

    const hideTranslationSpeech = () => {
        el.speakTranslation.hidden = true;
        el.speakTranslationExample.hidden = true;
    };

    const setShown = (element, shown) => {
        element.style.visibility = shown ? 'visible' : 'hidden';
        element.style.opacity = shown ? '1' : '0';
    };

    // A single action button is shown at a time: "Valider" while answering, "Suivant" once checked
    const setStep = (checked) => {
        el.submit.hidden = checked;
        el.next.hidden = !checked;
    };

    const hideFeedback = () => {
        setStep(false);
        setShown(el.feedback, false);
        el.feedback.classList.remove(...ALL_FEEDBACK_CLASSES);
        hideTranslationSpeech();
    };

    const showPanel = (matching, title, message) => {
        setShown(el.feedback, true);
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
        el.progressLabel.textContent = phaseLabel(phase);
        el.progressBar.max = total;
        el.progressBar.value = step;
        el.progressBar.setAttribute('aria-label', phaseLabel(phase));
        el.progressCount.textContent = `${step}/${total}`;
        setShown(el.progress, true);
    };

    return {
        enableSpeech: () => {
            speechEnabled = true;
        },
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

        getWord: () => el.word.textContent,
        getRealTranslation: () => el.realTranslation.textContent,
        getWordExample: () => el.wordExample.textContent,
        getTranslationExample: () => el.translationExample.textContent,
        showWord: (word, portuguese, progress, example) => {
            el.word.textContent = word;
            setExample(el.wordExample, example);
            showProgress(progress);
            setSpeakVisible(el.speakWord, portuguese);
            setSpeakVisible(el.speakWordExample, portuguese && Boolean(example));
            hideFeedback();
            el.input.value = '';
            el.input.focus();
        },

        getProposedTranslation: () => el.input.value,
        setInputDisabled: (disabled) => {
            el.input.disabled = disabled;
        },
        isInputFocused: () => doc.activeElement === el.input,

        setSubmitLoading: (loading) => el.submit.classList.toggle('loading', loading),
        setNextLoading: (loading) => {
            el.next.classList.toggle('loading', loading);
            el.next.disabled = loading;
        },
        isNextEnabled: () => !el.next.disabled,

        isAnswerChecked: () => !el.next.hidden,
        focusInput: () => el.input.focus(),
        showRetry: () => {
            setStep(false);
            hideTranslationSpeech();
            setExample(el.translationExample, null);
            showPanel('ALMOST', RETRY_MESSAGE, '');
        },
        showFeedback: ({matching, realTranslation, translationPortuguese, progress, translationExample}, message) => {
            showProgress(progress);
            setSpeakVisible(el.speakTranslation, translationPortuguese);
            setSpeakVisible(el.speakTranslationExample, translationPortuguese && Boolean(translationExample));
            setStep(true);
            setExample(el.translationExample, translationExample);
            showPanel(matching, realTranslation, message);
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
        onNext: (handler) => el.next.addEventListener('click', handler),
        onSpeakWord: (handler) => el.speakWord.addEventListener('click', handler),
        onSpeakTranslation: (handler) => el.speakTranslation.addEventListener('click', handler),
        onSpeakWordExample: (handler) => el.speakWordExample.addEventListener('click', handler),
        onSpeakTranslationExample: (handler) => el.speakTranslationExample.addEventListener('click', handler),
        onEnterOutsideInput: (handler) => doc.addEventListener('keydown', (event) => {
            if (event.key !== 'Enter' || el.input === doc.activeElement) return;
            if (handler()) event.preventDefault();
        }),
    };
};

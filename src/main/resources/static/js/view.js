import {ALL_FEEDBACK_CLASSES, feedbackClass, formatCountToConfirm, formatCountToLearn,} from './state.js';

export const createView = (doc = document) => {
    const byId = (id) => doc.getElementById(id);
    const el = {
        error: byId('error-span'),
        countToLearn: byId('remaining-words-count-to-learn-span'),
        countToConfirm: byId('remaining-words-count-to-confirm-span'),
        word: byId('word-to-learn-span'),
        input: byId('translation-input'),
        submit: byId('submit-button'),
        next: byId('next-button'),
        feedback: byId('result-feedback'),
        realTranslation: byId('real-translation-span'),
        learnedBadge: byId('learned-badge'),
        speakWord: byId('speak-word-button'),
        speakTranslation: byId('speak-translation-button'),
    };

    // Speak buttons stay hidden unless speech is enabled (see enableSpeech) and the text is Portuguese
    let speechEnabled = false;
    const setSpeakVisible = (button, visible) => {
        button.hidden = !(speechEnabled && visible);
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
        showWord: (word, portuguese = false) => {
            el.word.textContent = word;
            setSpeakVisible(el.speakWord, portuguese);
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

        isFeedbackVisible: () => el.feedback.style.visibility !== 'hidden',
        showFeedback: ({matching, realTranslation, learned, translationPortuguese = false}) => {
            setSpeakVisible(el.speakTranslation, translationPortuguese);
            setStep(true);
            el.feedback.style.visibility = 'visible';
            el.feedback.classList.remove(...ALL_FEEDBACK_CLASSES);
            const cssClass = feedbackClass(matching);
            if (cssClass) el.feedback.classList.add(cssClass);
            el.realTranslation.textContent = realTranslation;
            el.learnedBadge.style.display = learned ? '' : 'none';
            if (el.feedback.getBoundingClientRect().bottom > window.innerHeight) {
                el.feedback.scrollIntoView({behavior: 'smooth', block: 'nearest'});
            }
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
        onEnterOutsideInput: (handler) => doc.addEventListener('keydown', (event) => {
            if (event.key !== 'Enter' || el.input === doc.activeElement) return;
            if (handler()) event.preventDefault();
        }),
    };
};

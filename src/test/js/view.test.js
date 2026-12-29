import {beforeEach, describe, expect, it, vi} from 'vitest';
import {createView} from '../../main/resources/static/js/view.js';
import {loadPage} from './page.js';

const byId = (id) => document.getElementById(id);
const keydown = (key) => new KeyboardEvent('keydown', {key, bubbles: true, cancelable: true});

const progress = {phase: 'LEARNING', step: 1, total: 3, intervalDays: 0};
const answer = (fields) => ({translationPortuguese: false, progress, ...fields});

describe('view', () => {
    let view;

    beforeEach(() => {
        loadPage();
        view = createView(document);
    });

    describe('errors', () => {
        it('shows then clears an error', () => {
            view.showError('oops');
            expect(byId('error-span').style.display).toBe('block');
            expect(byId('error-span').textContent).toBe('oops');

            view.clearError();
            expect(byId('error-span').style.display).toBe('none');
            expect(byId('error-span').textContent).toBe('');
        });
    });

    describe('stats', () => {
        it('shows a placeholder while loading', () => {
            view.setStatsLoading();
            expect(byId('remaining-words-count-to-learn-span').textContent).toBe('…');
            expect(byId('remaining-words-count-to-confirm-span').textContent).toBe('…');
        });

        it('formats the counts', () => {
            view.setStats({countToLearn: 1, countToConfirm: 2});
            expect(byId('remaining-words-count-to-learn-span').textContent).toBe('1 à apprendre');
            expect(byId('remaining-words-count-to-confirm-span').textContent).toBe('2 en maîtrise');
        });
    });

    describe('showWord', () => {
        it('displays the word, resets the input and the feedback, and focuses the input', () => {
            view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'chien'}));
            byId('translation-input').value = 'old';

            view.showWord('dog', false, progress);

            expect(byId('word-to-learn-span').textContent).toBe('dog');
            expect(view.getProposedTranslation()).toBe('');
            expect(byId('result-feedback').style.visibility).toBe('hidden');
            expect(byId('result-feedback').classList.contains('matched')).toBe(false);
            expect(document.activeElement).toBe(byId('translation-input'));
        });
    });

    describe('examples', () => {
        const wordExample = () => byId('word-example');
        const translationExample = () => byId('translation-example');

        it('shows the sentence of the word', () => {
            view.showWord('champignon', false, progress, 'J’ai un champignon.');

            expect(wordExample().parentElement.hidden).toBe(false);
            expect(wordExample().textContent).toBe('J’ai un champignon.');
        });

        it('hides the sentence of a word without one', () => {
            view.showWord('champignon', false, progress, null);

            expect(wordExample().parentElement.hidden).toBe(true);
        });

        it('shows the sentence of the translation with the feedback only', () => {
            view.showFeedback(answer({
                matching: 'MATCHED', realTranslation: 'allumer', translationExample: 'Allume.',
            }));

            expect(translationExample().parentElement.hidden).toBe(false);
            expect(translationExample().textContent).toBe('Allume.');

            view.showRetry();

            expect(translationExample().parentElement.hidden).toBe(true);
        });
    });

    describe('speak buttons', () => {
        it('stay hidden until speech is enabled', () => {
            view.showWord('cão', true, progress);
            expect(byId('speak-word-button').hidden).toBe(true);
        });

        it('show only for Portuguese texts once enabled', () => {
            view.onSpeak(vi.fn());

            view.showWord('cão', true, progress);
            expect(byId('speak-word-button').hidden).toBe(false);

            view.showWord('chien', false, progress);
            expect(byId('speak-word-button').hidden).toBe(true);

            view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'cão', translationPortuguese: true}));
            expect(byId('speak-translation-button').hidden).toBe(false);

            view.showWord('chien', false, progress);
            expect(byId('speak-translation-button').hidden).toBe(true);
        });

        it('show next to Portuguese sentences only', () => {
            const wordButton = () => byId('speak-word-example-button');
            const translationButton = () => byId('speak-translation-example-button');
            view.onSpeak(vi.fn());

            view.showWord('cão', true, progress, 'O cão ladra.');
            expect(wordButton().hidden).toBe(false);

            view.showWord('cão', true, progress, null);
            expect(wordButton().hidden).toBe(true);

            view.showWord('chien', false, progress, 'Le chien aboie.');
            expect(wordButton().hidden).toBe(true);

            view.showFeedback(answer({
                matching: 'MATCHED', realTranslation: 'cão', translationPortuguese: true,
                translationExample: 'O cão ladra.',
            }));
            expect(translationButton().hidden).toBe(false);

            view.showRetry();
            expect(translationButton().hidden).toBe(true);
        });

        it('speak the text next to the clicked button', () => {
            const speak = vi.fn();
            view.onSpeak(speak);
            view.showWord('cão', true, progress, 'O cão ladra.');
            view.showFeedback(answer({
                matching: 'MATCHED', realTranslation: 'gato', translationExample: 'O gato mia.',
            }));

            byId('speak-word-button').click();
            byId('speak-translation-button').click();
            byId('speak-word-example-button').click();
            byId('speak-translation-example-button').click();

            expect(speak.mock.calls).toEqual([['cão'], ['gato'], ['O cão ladra.'], ['O gato mia.']]);
        });
    });

    describe('showFeedback', () => {
        it.each([
            ['MATCHED', 'matched'],
            ['CLOSED', 'closed'],
            ['NOT_MATCHED', 'not-matched'],
        ])('applies the %s style', (matching, cssClass) => {
            view.showFeedback(answer({matching, realTranslation: 'chien'}));

            expect(byId('next-button').hidden).toBe(false);
            expect(byId('result-feedback').style.visibility).toBe('visible');
            expect(byId('result-feedback').classList.contains(cssClass)).toBe(true);
        });

        it('replaces the previous state style', () => {
            view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'a'}));
            view.showFeedback(answer({matching: 'NOT_MATCHED', realTranslation: 'b'}));

            expect(byId('result-feedback').classList.contains('matched')).toBe(false);
            expect(byId('result-feedback').classList.contains('not-matched')).toBe(true);
        });

        it('swaps the "Valider" button for "Suivant", and back on the next word', () => {
            expect(byId('submit-button').hidden).toBe(false);
            expect(byId('next-button').hidden).toBe(true);

            view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'chien'}));
            expect(byId('submit-button').hidden).toBe(true);
            expect(byId('next-button').hidden).toBe(false);

            view.showWord('cat', false, progress);
            expect(byId('submit-button').hidden).toBe(false);
            expect(byId('next-button').hidden).toBe(true);
        });

        it('displays the translation and focuses the next button', () => {
            view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'chien'}));

            expect(byId('real-translation-span').textContent).toBe('chien');
            expect(document.activeElement).toBe(byId('next-button'));
        });

        it('displays the message and the updated progress', () => {
            view.showWord('dog', false, progress);

            view.showFeedback(answer({progress: {...progress, step: 2}}), 'Encore 1 bonne réponse');

            expect(byId('progress-message').textContent).toBe('Encore 1 bonne réponse');
            expect(byId('word-progress-bar').value).toBe(2);
        });
    });

    describe('showRetry', () => {
        it('asks to check the spelling and keeps the answer editable', () => {
            view.onSpeak(vi.fn());
            view.showWord('dog', false, progress);
            byId('translation-input').value = 'chein';
            view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'chien', translationPortuguese: true}));

            view.showRetry();

            expect(byId('result-feedback').classList.contains('almost')).toBe(true);
            expect(byId('result-feedback').classList.contains('matched')).toBe(false);
            expect(byId('real-translation-span').textContent).toBe('Presque, vérifiez l’orthographe');
            expect(byId('progress-message').textContent).toBe('');
            expect(byId('speak-translation-button').hidden).toBe(true);
            expect(byId('submit-button').hidden).toBe(false);
            expect(byId('next-button').hidden).toBe(true);
            expect(view.getProposedTranslation()).toBe('chein');
        });

        it('lets the input take the focus back', () => {
            view.focusInput();

            expect(document.activeElement).toBe(byId('translation-input'));
        });
    });

    describe('progress', () => {
        it.each([
            ['LEARNING', 1, 3, 'Apprentissage'],
            ['REVIEW', 3, 8, 'Révision'],
            ['MASTERED', 8, 8, 'Maîtrisé'],
        ])('shows the %s progress', (phase, step, total, label) => {
            view.showWord('dog', false, {phase, step, total, intervalDays: 0});

            expect(byId('word-progress-label').textContent).toBe(label);
            expect(byId('word-progress-bar').getAttribute('aria-label')).toBe(label);
            expect(byId('word-progress-bar').value).toBe(step);
            expect(byId('word-progress-bar').max).toBe(total);
            expect(byId('word-progress-count').textContent).toBe(`${step}/${total}`);
        });
    });

    describe('loading states', () => {
        it('toggles the submit loading class', () => {
            view.setSubmitLoading(true);
            expect(byId('submit-button').classList.contains('loading')).toBe(true);
            view.setSubmitLoading(false);
            expect(byId('submit-button').classList.contains('loading')).toBe(false);
        });

        it('disables the next button while loading', () => {
            view.setNextLoading(true);
            expect(byId('next-button').disabled).toBe(true);
            expect(byId('next-button').classList.contains('loading')).toBe(true);

            view.setNextLoading(false);
            expect(byId('next-button').disabled).toBe(false);
        });

        it('disables the input', () => {
            view.setInputDisabled(true);
            expect(byId('translation-input').disabled).toBe(true);
        });
    });

    describe('events', () => {
        it('calls onSubmit on button click', () => {
            const handler = vi.fn();
            view.onSubmit(handler);

            byId('submit-button').click();

            expect(handler).toHaveBeenCalledTimes(1);
        });

        it('calls onSubmit on Enter in the input', () => {
            const handler = vi.fn();
            view.onSubmit(handler);

            byId('translation-input').dispatchEvent(keydown('Enter'));

            expect(handler).toHaveBeenCalledTimes(1);
        });

        it('ignores other keys in the input', () => {
            const handler = vi.fn();
            view.onSubmit(handler);

            byId('translation-input').dispatchEvent(keydown('a'));

            expect(handler).not.toHaveBeenCalled();
        });

        it('calls onNext on button click', () => {
            const handler = vi.fn();
            view.onNext(handler);

            byId('next-button').click();

            expect(handler).toHaveBeenCalledTimes(1);
        });

        it('calls onNext on Enter outside the input once the answer is checked', () => {
            const handler = vi.fn();
            view.onNext(handler);
            view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'chien'}));
            const event = keydown('Enter');

            document.dispatchEvent(event);

            expect(handler).toHaveBeenCalledTimes(1);
            expect(event.defaultPrevented).toBe(true);
        });

        it.each([
            ['the answer is not checked', () => {
            }],
            ['the next word is loading', () => {
                view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'chien'}));
                view.setNextLoading(true);
            }],
            ['the input is focused', () => {
                view.showFeedback(answer({matching: 'MATCHED', realTranslation: 'chien'}));
                byId('translation-input').focus();
            }],
        ])('ignores Enter when %s', (_, arrange) => {
            const handler = vi.fn();
            view.onNext(handler);
            arrange();

            document.dispatchEvent(keydown('Enter'));

            expect(handler).not.toHaveBeenCalled();
        });
    });
});

package com.fgiannesini.web;

import com.fgiannesini.Dictionary;
import com.fgiannesini.Matching;
import com.fgiannesini.RemainingStats;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reminder/word")
public class ReminderController {

    private final Dictionary dictionary;

    @Autowired
    public ReminderController(Dictionary dictionary) {
        this.dictionary = dictionary;
    }

    @GetMapping("/next")
    public WordDto next() {
        var word = dictionary.next();
        return new WordDto(word.wordToLearn(), word.wordToLearnPortuguese(), word.progress());
    }

    // One transaction around find + update: the entity stays managed, so save() does not re-SELECT it
    @Transactional
    @PostMapping("/check")
    public TranslationResponseDto check(@RequestBody TranslationDto translation) {
        var result = dictionary.check(translation.wordToLearn(), translation.proposedTranslation(),
                Boolean.TRUE.equals(translation.secondAttempt()));
        var word = result.word();
        // The answer is not graded yet: do not reveal the translation
        if (result.matching() == Matching.ALMOST) {
            return new TranslationResponseDto(result.matching(), null, false, word.progress());
        }
        return new TranslationResponseDto(result.matching(), word.translation(),
                word.translationPortuguese(), word.progress());
    }

    @GetMapping("/remaining")
    public RemainingStats remainingWordsCountToLearn() {
        return dictionary.remainingStats();
    }
}

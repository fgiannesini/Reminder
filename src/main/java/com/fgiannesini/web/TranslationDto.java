package com.fgiannesini.web;

public record TranslationDto(String wordToLearn, String proposedTranslation, boolean secondAttempt) {
}

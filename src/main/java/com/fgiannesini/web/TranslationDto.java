package com.fgiannesini.web;

import org.jspecify.annotations.Nullable;

public record TranslationDto(String wordToLearn, String proposedTranslation, @Nullable Boolean secondAttempt) {
}

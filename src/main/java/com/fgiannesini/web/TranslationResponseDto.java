package com.fgiannesini.web;

import com.fgiannesini.Matching;
import com.fgiannesini.Progress;
import org.jspecify.annotations.Nullable;

public record TranslationResponseDto(Matching matching, @Nullable String realTranslation, boolean translationPortuguese,
                                     Progress progress, String translationExample) {
}

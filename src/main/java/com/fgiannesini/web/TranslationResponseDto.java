package com.fgiannesini.web;

import com.fgiannesini.Matching;
import com.fgiannesini.Progress;

public record TranslationResponseDto(Matching matching, String realTranslation, boolean translationPortuguese,
                                     Progress progress, String translationExample) {
}

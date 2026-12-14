package com.fgiannesini.web;

import com.fgiannesini.original.CsvOriginalWord;
import org.jspecify.annotations.Nullable;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;

@Configuration
@ImportRuntimeHints(NativeHints.Registrar.class)
public class NativeHints {

    static class Registrar implements RuntimeHintsRegistrar {
        @Override
        public void registerHints(RuntimeHints hints, @Nullable ClassLoader classLoader) {
            hints.resources().registerPattern("dictionary.csv");
            hints.resources().registerPattern("static/**");
            // Spring Data reads the bytecode of a projection interface to find its properties
            hints.resources().registerPattern("com/fgiannesini/web/storage/WordCardProjection.class");
            hints.resources().registerResourceBundle("opencsv");
            hints.reflection().registerType(CsvOriginalWord.class, MemberCategory.values());
        }
    }
}

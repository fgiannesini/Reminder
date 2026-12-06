package com.fgiannesini.web;

import com.fgiannesini.Dictionary;
import com.fgiannesini.NextGenerator;
import com.fgiannesini.RecentWordsWindow;
import com.fgiannesini.original.OriginalDictionary;
import com.fgiannesini.storage.StorageHandler;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration
public class ReminderConfigurationForTest {

    @Bean
    public OriginalDictionary originalDictionary() {
        return new OriginalDictionary(getClass().getClassLoader().getResource("dictionary-for-test.csv"));
    }

    @Bean
    public Dictionary dictionary(StorageHandler storageHandler) {
        return new Dictionary(new NextGenerator(), storageHandler, new RecentWordsWindow());
    }
}

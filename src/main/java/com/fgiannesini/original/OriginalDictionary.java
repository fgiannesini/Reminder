package com.fgiannesini.original;

import com.fgiannesini.Example;
import com.fgiannesini.Word;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class OriginalDictionary {

    private final URL csvUrl;

    public OriginalDictionary(URL csvUrl) {
        this.csvUrl = csvUrl;
    }

    public List<Word> load() throws IOException {
        return readCsvFile(csvUrl)
                .stream()
                .map(CsvOriginalWord::toWord)
                .toList();
    }

    public Map<String, List<Word>> findDuplicates(List<Word> words) {
        Map<String, List<Word>> groups = new LinkedHashMap<>();
        for (Word word : words) {
            groups.computeIfAbsent(word.wordToLearn(), key -> new ArrayList<>()).add(word);
            if (!word.translation().equals(word.wordToLearn())) {
                groups.computeIfAbsent(word.translation(), key -> new ArrayList<>()).add(word);
            }
        }
        return groups.entrySet().stream()
                .filter(e -> e.getValue().size() > 1
                        && e.getValue().stream().anyMatch(word -> word.example().equals(Example.NONE)))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    private List<CsvOriginalWord> readCsvFile(URL url) throws IOException {
        try (Reader reader = new InputStreamReader(url.openStream(), StandardCharsets.UTF_8)) {
            CsvToBean<CsvOriginalWord> cb = new CsvToBeanBuilder<CsvOriginalWord>(reader)
                    .withType(CsvOriginalWord.class)
                    .withSeparator(';')
                    .build();
            return cb.parse();
        }
    }
}

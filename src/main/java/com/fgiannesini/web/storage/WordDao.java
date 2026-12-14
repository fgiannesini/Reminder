package com.fgiannesini.web.storage;

import com.fgiannesini.Example;
import com.fgiannesini.SmRepetition;
import com.fgiannesini.Word;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "word", indexes = @Index(name = "idx_word_sm_review", columnList = "smRepetitions, nextReview"),
        uniqueConstraints = @UniqueConstraint(name = "uk_word_translation", columnNames = {"word", "translation"}))
public final class WordDao {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "word_seq")
    @SequenceGenerator(name = "word_seq", sequenceName = "word_seq", allocationSize = 50)
    private Long id;
    @Column(nullable = false)
    private String word;
    @Column(nullable = false)
    private String translation;
    private int checkedCount;
    private LocalDateTime nextReview;
    private int smRepetitions;
    private float easeFactor;
    private int intervalDays;
    private boolean wordToLearnPortuguese;
    private String sentence;
    private String translationSentence;

    public WordDao(
            String word,
            String translation,
            int checkedCount,
            LocalDateTime nextReview,
            int smRepetitions,
            float easeFactor,
            int intervalDays,
            boolean wordToLearnPortuguese,
            String sentence,
            String translationSentence,
            Long id
    ) {
        this.word = word;
        this.translation = translation;
        this.checkedCount = checkedCount;
        this.nextReview = nextReview;
        this.smRepetitions = smRepetitions;
        this.easeFactor = easeFactor;
        this.intervalDays = intervalDays;
        this.wordToLearnPortuguese = wordToLearnPortuguese;
        this.sentence = sentence;
        this.translationSentence = translationSentence;
        this.id = id;
    }

    public WordDao() {
    }

    public static WordDao fromWord(Word word) {
        var sm = word.smRepetition();
        return new WordDao(word.wordToLearn(), word.translation(), word.checkedCount(),
                sm.nextReview(), sm.repetitions(), sm.easeFactor(), sm.intervalDays(), word.wordToLearnPortuguese(),
                word.example().sentence(), word.example().translationSentence(), word.id());
    }

    public Word toWord() {
        return new Word(word, translation, checkedCount,
                new SmRepetition(nextReview, smRepetitions, easeFactor, intervalDays),
                wordToLearnPortuguese, new Example(sentence, translationSentence), id);
    }

    public Long getId() {
        return id;
    }

    void setExample(Example example) {
        sentence = example.sentence();
        translationSentence = example.translationSentence();
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        WordDao wordDao = (WordDao) o;
        return Objects.equals(word, wordDao.word) && Objects.equals(translation, wordDao.translation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(word, translation);
    }
}

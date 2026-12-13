package com.fgiannesini.web;

import com.fgiannesini.*;
import com.fgiannesini.storage.StorageHandler;
import com.fgiannesini.web.storage.WordRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.io.IOException;
import java.util.List;
import java.util.Map;


@AutoConfigureRestTestClient
public class ReminderControllerIntegrationTest implements TestContainerIntegrationTest {

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private WordRepository wordRepository;

    @Autowired
    private StorageHandler storageHandler;

    @Autowired
    private Dictionary dictionary;

    // The server commits in its own thread, a test transaction would not roll it back: restore the seed by hand
    @AfterEach
    void restoreDatabase() throws IOException {
        wordRepository.deleteAll();
        dictionary.load(new ReminderConfigurationForTest().originalDictionary().load());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    public void Should_get_next_word_with_its_language(boolean portuguese) {
        givenOnlyWord(new Word("ou seja", "c'est à dire", 0, SmRepetition.DEFAULT, portuguese));

        restTestClient
                .get().uri("/reminder/word/next")
                .exchange()
                .expectStatus().isOk()
                .expectBody(WordDto.class).isEqualTo(new WordDto("ou seja", portuguese,
                        new Progress(Progress.Phase.LEARNING, 0, 3, 0)));
    }

    @Test
    public void Should_post_a_valid_translation() {
        restTestClient
                .post().uri("/reminder/word/check")
                // A page opened before the second attempt existed does not send the field
                .body(Map.of("wordToLearn", "ou seja", "proposedTranslation", "c'est à dire"))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.MATCHED, "c'est à dire", false,
                        new Progress(Progress.Phase.LEARNING, 1, 3, 0)));
    }

    @Test
    public void Should_tell_when_a_word_is_learned_and_its_translation_is_portuguese() {
        givenOnlyWord(new Word("c'est à dire", "ou seja", 2, SmRepetition.DEFAULT, false));

        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto("c'est à dire", "ou seja", false))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.MATCHED, "ou seja", true,
                        new Progress(Progress.Phase.REVIEW, 1, 8, 1)));
    }

    @Test
    public void Should_check_a_word_with_one_select_and_one_update() {
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        long before = statistics.getPrepareStatementCount();

        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto("ou seja", "c'est à dire", false))
                .exchange()
                .expectStatus().isOk();

        Assertions.assertEquals(2, statistics.getPrepareStatementCount() - before);
    }

    @Test
    public void Should_offer_a_second_attempt_without_revealing_the_translation() {
        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto("ou seja", "c'est à dir", false))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.ALMOST, null, false,
                        new Progress(Progress.Phase.LEARNING, 0, 3, 0)));

        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto("ou seja", "c'est à dir", true))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.NOT_MATCHED, "c'est à dire", false,
                        new Progress(Progress.Phase.LEARNING, 0, 3, 0)));
    }

    @Test
    public void Should_get_remaining_stats() {
        restTestClient
                .get().uri("/reminder/word/remaining")
                .exchange()
                .expectStatus().isOk()
                .expectBody(RemainingStats.class).isEqualTo(new RemainingStats(4, 0));
    }

    private void givenOnlyWord(Word word) {
        wordRepository.deleteAll();
        storageHandler.save(List.of(word));
    }
}

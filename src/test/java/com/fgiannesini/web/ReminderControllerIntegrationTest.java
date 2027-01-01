package com.fgiannesini.web;

import com.fgiannesini.*;
import com.fgiannesini.original.OriginalDictionary;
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
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;


@AutoConfigureRestTestClient
public class ReminderControllerIntegrationTest implements TestContainerIntegrationTest {

    private static final String PORTUGUESE_SENTENCE = "Ou seja, está feito.";
    private static final String FRENCH_SENTENCE = "C'est à dire, c'est fait.";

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

    @Autowired
    private OriginalDictionary originalDictionary;

    // The server commits in its own thread, a test transaction would not roll it back: restore the seed by hand
    @AfterEach
    void restoreDatabase() throws IOException {
        wordRepository.deleteAll();
        dictionary.load(originalDictionary.load());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    public void Should_get_next_word_with_its_language(boolean portuguese) {
        givenOnlyWord(new Word("ou seja", "c'est à dire", 0, SmRepetition.DEFAULT, portuguese));

        restTestClient
                .get().uri("/reminder/word/next")
                .exchange()
                .expectStatus().isOk()
                .expectBody(WordDto.class).isEqualTo(new WordDto(idOf("ou seja"), "ou seja", portuguese,
                        new Progress(Progress.Phase.LEARNING, 0, 3, 0), null));
    }

    @Test
    public void Should_get_next_word_with_the_example_in_its_language() {
        givenOnlyWord(new Word("c'est à dire", "ou seja", 0, SmRepetition.DEFAULT, false)
                .withExample(new Example(FRENCH_SENTENCE, PORTUGUESE_SENTENCE)));

        restTestClient
                .get().uri("/reminder/word/next")
                .exchange()
                .expectStatus().isOk()
                .expectBody(WordDto.class).isEqualTo(new WordDto(idOf("c'est à dire"), "c'est à dire", false,
                        new Progress(Progress.Phase.LEARNING, 0, 3, 0), FRENCH_SENTENCE));
    }

    @Test
    public void Should_post_a_valid_translation() {
        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto(idOf("ou seja"), "c'est à dire", false))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.MATCHED, "c'est à dire", false,
                        new Progress(Progress.Phase.LEARNING, 1, 3, 0), FRENCH_SENTENCE));
    }

    @Test
    public void Should_tell_when_a_word_is_learned_and_its_translation_is_portuguese() {
        givenOnlyWord(new Word("c'est à dire", "ou seja", 2, SmRepetition.DEFAULT, false));

        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto(idOf("c'est à dire"), "ou seja", false))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.MATCHED, "ou seja", true,
                        new Progress(Progress.Phase.REVIEW, 1, 8, 1), null));
    }

    @Test
    public void Should_check_a_word_with_one_select_and_one_update() {
        var id = idOf("ou seja");
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        long before = statistics.getPrepareStatementCount();

        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto(id, "c'est à dire", false))
                .exchange()
                .expectStatus().isOk();

        Assertions.assertEquals(2, statistics.getPrepareStatementCount() - before);
    }

    @Test
    public void Should_offer_a_second_attempt_without_revealing_the_translation() {
        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto(idOf("ou seja"), "c'est à dir", false))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.ALMOST, null, false,
                        new Progress(Progress.Phase.LEARNING, 0, 3, 0), null));

        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto(idOf("ou seja"), "c'est à dir", true))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.NOT_MATCHED, "c'est à dire", false,
                        new Progress(Progress.Phase.LEARNING, 0, 3, 0), FRENCH_SENTENCE));
    }

    @Test
    public void Should_get_remaining_stats() {
        restTestClient
                .get().uri("/reminder/word/remaining")
                .exchange()
                .expectStatus().isOk()
                .expectBody(RemainingStats.class).isEqualTo(new RemainingStats(4, 0));
    }

    @Test
    public void Should_honour_the_contract_of_the_next_word() throws IOException {
        givenOnlyWord(new Word("ou seja", "c'est à dire", 3, new SmRepetition(null, 2, 2.5f, 6), true)
                .withExample(new Example(PORTUGUESE_SENTENCE, FRENCH_SENTENCE)));

        restTestClient
                .get().uri("/reminder/word/next")
                .exchange()
                .expectStatus().isOk()
                .expectBody().json(contractWithId("next.json", idOf("ou seja")), JsonCompareMode.STRICT);
    }

    @Test
    public void Should_honour_the_contract_of_a_translation_check() throws IOException {
        givenOnlyWord(new Word("c'est à dire", "ou seja", 3, new SmRepetition(null, 2, 2.5f, 6), false)
                .withExample(new Example(FRENCH_SENTENCE, PORTUGUESE_SENTENCE)));

        restTestClient
                .post().uri("/reminder/word/check")
                .contentType(MediaType.APPLICATION_JSON)
                .body(contractWithId("check-request.json", idOf("c'est à dire")))
                .exchange()
                .expectStatus().isOk()
                .expectBody().json(contract("check-response.json"), JsonCompareMode.STRICT);
    }

    @Test
    public void Should_honour_the_contract_of_the_remaining_stats() throws IOException {
        var nextReview = LocalDateTime.now();
        wordRepository.deleteAll();
        storageHandler.save(List.of(
                new Word("obrigado", "merci"),
                new Word("ou seja", "c'est à dire", 3, new SmRepetition(nextReview, 1, 2.5f, 1)),
                new Word("bom dia", "bonjour", 3, new SmRepetition(nextReview, 2, 2.5f, 6))));

        restTestClient
                .get().uri("/reminder/word/remaining")
                .exchange()
                .expectStatus().isOk()
                .expectBody().json(contract("remaining.json"), JsonCompareMode.STRICT);
    }

    private static String contract(String name) throws IOException {
        return new ClassPathResource("contract/" + name).getContentAsString(StandardCharsets.UTF_8);
    }

    private static String contractWithId(String name, long id) throws IOException {
        var mapper = JsonMapper.shared();
        var node = (ObjectNode) mapper.readTree(contract(name));
        return mapper.writeValueAsString(node.put("id", id));
    }

    private long idOf(String wordToLearn) {
        return TestContainerIntegrationTest.idOf(storageHandler, wordToLearn);
    }

    private void givenOnlyWord(Word word) {
        wordRepository.deleteAll();
        storageHandler.save(List.of(word));
    }
}

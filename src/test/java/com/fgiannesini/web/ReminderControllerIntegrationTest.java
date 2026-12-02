package com.fgiannesini.web;

import com.fgiannesini.Matching;
import com.fgiannesini.RemainingStats;
import jakarta.persistence.EntityManagerFactory;
import jakarta.transaction.Transactional;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient;


@AutoConfigureRestTestClient
@Transactional
public class ReminderControllerIntegrationTest implements TestContainerIntegrationTest {

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    public void Should_get_next_word_to_translate() {
        restTestClient
                .get().uri("/reminder/word/next")
                .exchange()
                .expectStatus().isOk()
                .expectBody(WordDto.class)
                .value(dto -> {
                    Assertions.assertNotNull(dto);
                    Assertions.assertFalse(dto.value().isBlank());
                });
    }

    @Test
    public void Should_post_a_valid_translation() {
        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto("ou seja", "c'est à dire"))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TranslationResponseDto.class).isEqualTo(new TranslationResponseDto(Matching.MATCHED, "c'est à dire", false, false));
    }

    // Outside the class-level transaction, so that we count the statements really issued by the server thread
    @Test
    @Transactional(Transactional.TxType.NOT_SUPPORTED)
    public void Should_check_a_word_with_one_select_and_one_update() {
        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        long before = statistics.getPrepareStatementCount();

        restTestClient
                .post().uri("/reminder/word/check")
                .body(new TranslationDto("ou seja", "c'est à dire"))
                .exchange()
                .expectStatus().isOk();

        Assertions.assertEquals(2, statistics.getPrepareStatementCount() - before);
    }

    @Test
    public void Should_get_remaining_stats() {
        restTestClient
                .get().uri("/reminder/word/remaining")
                .exchange()
                .expectStatus().isOk()
                .expectBody(RemainingStats.class).isEqualTo(new RemainingStats(4, 0));
    }
}

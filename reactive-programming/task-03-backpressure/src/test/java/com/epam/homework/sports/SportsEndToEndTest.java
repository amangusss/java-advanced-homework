package com.epam.homework.sports;

import static org.assertj.core.api.Assertions.assertThat;

import com.epam.homework.sports.sport.Sport;
import com.epam.homework.sports.sport.SportRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Whole application, real HTTP, real R2DBC (H2): the ETL runs at startup against a local Wikidata stub,
 * then the loaded data is read and extended through the public API.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class SportsEndToEndTest {

    /** 25 real names, plus a duplicate, an entity id without a label and a blank label: 25 sports must be stored. */
    private static final List<String> EXPECTED = IntStream.rangeClosed(1, 25).mapToObj(i -> "Sport " + i).toList();

    private static final StubWikidataServer STUB = new StubWikidataServer(stubLabels());

    private static List<String> stubLabels() {
        List<String> labels = new ArrayList<>(EXPECTED);
        labels.add("Sport 3");
        labels.add("Q42");
        labels.add("  ");
        return labels;
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("etl.enabled", () -> "true");
        registry.add("etl.wikidata.base-url", STUB::baseUrl);
        registry.add("spring.r2dbc.url", () -> "r2dbc:h2:mem:///e2e;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE");
    }

    @AfterAll
    static void stopStub() {
        STUB.close();
    }

    @Autowired
    WebTestClient client;

    @Autowired
    SportRepository repository;

    @Test
    void etlSendsSparqlRequestWithUserAgent() {
        assertThat(STUB.requests()).hasSize(1);
        assertThat(STUB.requests().get(0).getPath()).isEqualTo("/sparql");
        assertThat(STUB.requests().get(0).getQuery()).startsWith("query=SELECT");
        assertThat(STUB.userAgents().get(0)).isEqualTo("reactive-homework-etl/1.0");
    }

    @Test
    void etlLoadedEverySportOnce() {
        List<String> names = client.get().uri("/api/v1/sport").exchange()
                .expectStatus().isOk()
                .returnResult(Sport.class).getResponseBody()
                .map(Sport::name).collectList().block();

        assertThat(names).containsAll(EXPECTED).doesNotHaveDuplicates().doesNotContain("Q42", "", "  ");
    }

    @Test
    void searchFindsEtlLoadedSports() {
        client.get().uri("/api/v1/sport?q=sport 2").exchange()
                .expectStatus().isOk()
                .expectBody()
                // "Sport 2" and "Sport 20".."Sport 25"
                .jsonPath("$.length()").isEqualTo(7);
    }

    @Test
    void createdSportIsFoundAndDuplicateOfLoadedSportIsRejected() {
        client.post().uri("/api/v1/sport/Curling").exchange().expectStatus().isCreated();
        client.get().uri("/api/v1/sport?q=curl").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$[0].name").isEqualTo("Curling");

        client.post().uri("/api/v1/sport/Sport 7").exchange().expectStatus().isEqualTo(409);
        client.post().uri("/api/v1/sport/Curling").exchange().expectStatus().isEqualTo(409);
        assertThat(repository.findByNameContainingIgnoreCase("curling").count().block()).isEqualTo(1);
    }
}

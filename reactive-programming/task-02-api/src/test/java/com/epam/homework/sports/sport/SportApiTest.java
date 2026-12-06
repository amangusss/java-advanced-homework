package com.epam.homework.sports.sport;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class SportApiTest {

    @Autowired
    WebTestClient client;

    @Autowired
    SportRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll().block();
    }

    @Test
    void createReturns201WithSport() {
        client.post().uri("/api/v1/sport/Football").exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Football")
                .jsonPath("$.id").isNumber();
        assertThat(repository.existsByName("Football").block()).isTrue();
    }

    @Test
    void createDuplicateReturns409() {
        client.post().uri("/api/v1/sport/Football").exchange().expectStatus().isCreated();

        client.post().uri("/api/v1/sport/Football").exchange()
                .expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.detail").isEqualTo("Sport 'Football' already exists");
        assertThat(repository.count().block()).isEqualTo(1);
    }

    @Test
    void searchFindsByPartOfNameIgnoringCase() {
        for (String name : new String[] {"Football", "Tennis", "Table football"}) {
            client.post().uri("/api/v1/sport/{n}", name).exchange().expectStatus().isCreated();
        }

        client.get().uri("/api/v1/sport?q=FOOT").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(2);
        client.get().uri("/api/v1/sport?q=golf").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void searchWithoutQueryReturnsAll() {
        client.post().uri("/api/v1/sport/Tennis").exchange().expectStatus().isCreated();

        client.get().uri("/api/v1/sport").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(1);
    }
}

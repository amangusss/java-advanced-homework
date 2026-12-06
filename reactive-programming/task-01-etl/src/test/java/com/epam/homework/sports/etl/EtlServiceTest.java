package com.epam.homework.sports.etl;

import static org.assertj.core.api.Assertions.assertThat;

import com.epam.homework.sports.sport.Sport;
import com.epam.homework.sports.sport.SportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@SpringBootTest
@ActiveProfiles("test")
class EtlServiceTest {

    private static final String BODY = """
            {"results": {"bindings": [
              {"sport": {"value": "http://www.wikidata.org/entity/Q1"}, "sportLabel": {"value": "Football"}},
              {"sport": {"value": "http://www.wikidata.org/entity/Q2"}, "sportLabel": {"value": "  Tennis "}},
              {"sport": {"value": "http://www.wikidata.org/entity/Q3"}, "sportLabel": {"value": "Football"}},
              {"sport": {"value": "http://www.wikidata.org/entity/Q4"}, "sportLabel": {"value": "Q4"}},
              {"sport": {"value": "http://www.wikidata.org/entity/Q5"}, "sportLabel": {"value": ""}}
            ]}}""";

    @Autowired
    SportRepository repository;

    EtlService etlService;

    @BeforeEach
    void setUp() {
        ExchangeFunction stub = request -> Mono.just(ClientResponse.create(HttpStatus.OK)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body(BODY)
                .build());
        WikidataProperties properties = new WikidataProperties("http://localhost", "/sparql", "test", "SELECT 1");
        WikidataClient client = new WikidataClient(WebClient.builder().exchangeFunction(stub).build(), properties);
        etlService = new EtlService(client, repository);
        repository.deleteAll().block();
    }

    @Test
    void savesDistinctNonBlankNames() {
        StepVerifier.create(etlService.run().map(Sport::name))
                .expectNext("Football", "Tennis")
                .verifyComplete();

        assertThat(repository.findAll().map(Sport::name).collectList().block())
                .containsExactlyInAnyOrder("Football", "Tennis");
    }

    @Test
    void secondRunDoesNotCreateDuplicates() {
        etlService.run().blockLast();

        StepVerifier.create(etlService.run()).verifyComplete();
        assertThat(repository.count().block()).isEqualTo(2);
    }
}

package com.epam.homework.sports.etl;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

class WikidataClientTest {

    @Test
    void sendsSparqlQueryAsEncodedQueryParameter() {
        AtomicReference<URI> sent = new AtomicReference<>();
        ExchangeFunction stub = request -> {
            sent.set(request.url());
            return Mono.just(ClientResponse.create(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{\"results\":{\"bindings\":[]}}")
                    .build());
        };
        String query = "SELECT ?s WHERE { ?s wdt:P31 wd:Q31629 . } LIMIT 5";
        WikidataClient client = new WikidataClient(
                WebClient.builder().baseUrl("http://localhost").exchangeFunction(stub).build(),
                new WikidataProperties("http://localhost", "/sparql", "test", query));

        client.fetchSportNames().blockLast();

        assertThat(sent.get().getPath()).isEqualTo("/sparql");
        assertThat(sent.get().getQuery()).isEqualTo("query=" + query);
        assertThat(sent.get().getRawQuery()).doesNotContain(" ", "{", "}");
    }
}

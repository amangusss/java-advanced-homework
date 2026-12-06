package com.epam.homework.sports.etl;

import java.time.Duration;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.reactive.JdkClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.util.retry.Retry;
import tools.jackson.databind.JsonNode;

/**
 * Loads sports from the public Wikidata SPARQL endpoint and turns the JSON response into a stream of names.
 * The response is parsed inside the reactive pipeline: Mono&lt;JsonNode&gt; -> Flux&lt;binding&gt; -> Flux&lt;name&gt;.
 */
@Component
public class WikidataClient {

    /** The label service falls back to the entity id (Q123) when an entity has no English label. */
    private static final Pattern ENTITY_ID = Pattern.compile("Q\\d+");

    private final WebClient webClient;
    private final WikidataProperties properties;

    @Autowired
    public WikidataClient(WebClient.Builder builder, WikidataProperties properties) {
        // JDK HttpClient instead of the default Reactor Netty: query.wikidata.org answered every Netty request
        // with 429 (Retry-After 1000) while the same request from the JDK client and curl returned 200
        this(builder.clientConnector(new JdkClientHttpConnector())
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.USER_AGENT, properties.userAgent())
                .defaultHeader(HttpHeaders.ACCEPT, "application/sparql-results+json")
                .build(), properties);
    }

    WikidataClient(WebClient webClient, WikidataProperties properties) {
        this.webClient = webClient;
        this.properties = properties;
    }

    public Flux<String> fetchSportNames() {
        return webClient.get()
                .uri(uri -> uri.path(properties.path())
                        .queryParam("query", "{query}")
                        .build(properties.query()))
                .retrieve()
                .bodyToMono(JsonNode.class)
                // the public endpoint is sometimes unavailable (5xx): retry with backoff.
                // 429 is not retried: Wikimedia answers it with Retry-After of many minutes
                // (use a descriptive User-Agent and do not hammer the endpoint)
                .retryWhen(Retry.backoff(4, Duration.ofSeconds(3))
                        .filter(WikidataClient::isTransient))
                .flatMapMany(body -> Flux.fromIterable(body.path("results").path("bindings")))
                .map(binding -> binding.path("sportLabel").path("value").asString(""))
                .map(String::strip)
                .filter(name -> !name.isEmpty() && !ENTITY_ID.matcher(name).matches());
    }

    private static boolean isTransient(Throwable e) {
        return e instanceof WebClientResponseException r && r.getStatusCode().is5xxServerError();
    }
}

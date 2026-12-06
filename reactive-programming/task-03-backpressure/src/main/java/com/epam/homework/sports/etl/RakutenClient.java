package com.epam.homework.sports.etl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import tools.jackson.databind.JsonNode;

/**
 * Calls the Rakuten Ichiba Item Search API and turns the JSON response into a stream of item names.
 * The response is parsed inside the reactive pipeline: Mono&lt;JsonNode&gt; -> Flux&lt;item&gt; -> Flux&lt;name&gt;.
 */
@Component
public class RakutenClient {

    private final WebClient webClient;
    private final RakutenProperties properties;

    @Autowired
    public RakutenClient(WebClient.Builder builder, RakutenProperties properties) {
        this.webClient = builder.baseUrl(properties.baseUrl()).build();
        this.properties = properties;
    }

    RakutenClient(WebClient webClient, RakutenProperties properties) {
        this.webClient = webClient;
        this.properties = properties;
    }

    public Flux<String> fetchItemNames() {
        return webClient.get()
                .uri(uri -> uri.path(properties.path())
                        .queryParam("format", "json")
                        .queryParam("applicationId", properties.applicationId())
                        .queryParam("keyword", properties.keyword())
                        .queryParam("hits", properties.hits())
                        .build())
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMapMany(body -> Flux.fromIterable(body.path("Items")))
                // old API wraps each element as {"Item": {...}}, the new one returns the item directly
                .map(element -> element.has("Item") ? element.get("Item") : element)
                .map(item -> item.path("itemName").asString(""))
                .map(String::strip)
                .filter(name -> !name.isEmpty());
    }
}

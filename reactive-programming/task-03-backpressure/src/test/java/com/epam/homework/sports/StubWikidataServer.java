package com.epam.homework.sports;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Local stand-in for query.wikidata.org: serves a fixed SPARQL JSON result with the real content type
 * and records every request, so end-to-end tests need no network.
 */
final class StubWikidataServer implements AutoCloseable {

    private final HttpServer server;
    private final List<URI> requests = new CopyOnWriteArrayList<>();
    private final List<String> userAgents = new CopyOnWriteArrayList<>();

    StubWikidataServer(List<String> labels) {
        String body = labels.stream()
                .map(label -> "{\"sport\": {\"value\": \"http://www.wikidata.org/entity/Q1\"},"
                        + " \"sportLabel\": {\"value\": \"" + label + "\"}}")
                .collect(Collectors.joining(",", "{\"results\": {\"bindings\": [", "]}}"));
        try {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/sparql", exchange -> {
            requests.add(exchange.getRequestURI());
            userAgents.add(exchange.getRequestHeaders().getFirst("User-Agent"));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/sparql-results+json;charset=utf-8");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    String baseUrl() {
        return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
    }

    List<URI> requests() {
        return requests;
    }

    List<String> userAgents() {
        return userAgents;
    }

    @Override
    public void close() {
        server.stop(0);
    }
}

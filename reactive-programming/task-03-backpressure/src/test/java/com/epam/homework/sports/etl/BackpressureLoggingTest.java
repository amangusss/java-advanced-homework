package com.epam.homework.sports.etl;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.epam.homework.sports.sport.SportRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;

/** The homework asks to log the operations and see: request(20), 20 x onNext, request(20), ... This checks it. */
@SpringBootTest
@ActiveProfiles("test")
class BackpressureLoggingTest {

    @Autowired
    SportRepository repository;

    private final Logger subscriberLogger = (Logger) LoggerFactory.getLogger(BatchSubscriber.class);
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void attachAppender() {
        repository.deleteAll().block();
        appender = new ListAppender<>();
        appender.start();
        subscriberLogger.addAppender(appender);
    }

    @AfterEach
    void detachAppender() {
        subscriberLogger.detachAppender(appender);
    }

    @Test
    void logsRequestTwentyThenTwentyOnNextRepeatedly() {
        EtlService service = new EtlService(clientReturning(45), repository);

        assertThat(service.run().block()).isEqualTo(45L);

        List<String> events = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .map(message -> message.startsWith("onNext") ? "onNext" : message)
                .collect(Collectors.toCollection(ArrayList::new));

        List<String> expected = new ArrayList<>();
        expected.add("onSubscribe: request(20)");
        expected.addAll(java.util.Collections.nCopies(20, "onNext"));
        expected.add("batch of 20 done: request(20)");
        expected.addAll(java.util.Collections.nCopies(20, "onNext"));
        expected.add("batch of 20 done: request(20)");
        expected.addAll(java.util.Collections.nCopies(5, "onNext"));
        expected.add("onComplete after 45 elements");
        assertThat(events).isEqualTo(expected);
    }

    private static WikidataClient clientReturning(int count) {
        String bindings = IntStream.rangeClosed(1, count)
                .mapToObj(i -> "{\"sportLabel\": {\"value\": \"Sport " + i + "\"}}")
                .collect(Collectors.joining(","));
        String body = "{\"results\": {\"bindings\": [" + bindings + "]}}";
        WebClient webClient = WebClient.builder()
                .exchangeFunction(request -> reactor.core.publisher.Mono.just(ClientResponse.create(HttpStatus.OK)
                        .header("Content-Type", "application/sparql-results+json")
                        .body(body)
                        .build()))
                .build();
        return new WikidataClient(webClient, new WikidataProperties("http://localhost", "/sparql", "test", "SELECT 1"));
    }
}

package com.epam.homework.sports.etl;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class BatchSubscriberTest {

    @Test
    void requestsTwentyAtATimeAndProcessesEverything() {
        List<Long> requests = new ArrayList<>();
        Flux<Integer> upstream = Flux.range(1, 45).doOnRequest(requests::add);

        StepVerifier.create(Mono.<Long>create(sink -> upstream.subscribe(new BatchSubscriber<>(20, sink))))
                .expectNext(45L)
                .verifyComplete();

        // 45 elements: batches of 20, 20 and 5; the third request(20) is the one that sees onComplete
        assertThat(requests).containsExactly(20L, 20L, 20L);
    }

    @Test
    void propagatesUpstreamError() {
        Flux<Integer> upstream = Flux.concat(Flux.range(1, 3), Flux.error(new IllegalStateException("boom")));

        StepVerifier.create(Mono.<Long>create(sink -> upstream.subscribe(new BatchSubscriber<>(20, sink))))
                .expectErrorMessage("boom")
                .verify();
    }
}

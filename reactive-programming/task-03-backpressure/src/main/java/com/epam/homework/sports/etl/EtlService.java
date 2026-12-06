package com.epam.homework.sports.etl;

import com.epam.homework.sports.sport.Sport;
import com.epam.homework.sports.sport.SportRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class EtlService {

    static final int BATCH_SIZE = 20;

    private final WikidataClient client;
    private final SportRepository repository;

    public EtlService(WikidataClient client, SportRepository repository) {
        this.client = client;
        this.repository = repository;
    }

    /** Extract (Wikidata) -> Transform (name -> Sport) -> Load (reactive repository). Skips names already stored. */
    Flux<Sport> pipeline() {
        return client.fetchSportNames()
                .distinct()
                .map(Sport::ofName)
                // prefetch 1: concatMap itself asks upstream for one element at a time
                .concatMap(sport -> repository.existsByName(sport.name())
                        .filter(exists -> !exists)
                        .flatMap(exists -> repository.save(sport)), 1);
    }

    /** Runs the pipeline with backpressure: the subscriber requests {@value #BATCH_SIZE} elements at a time. */
    public Mono<Long> run() {
        return Mono.create(sink -> pipeline().subscribe(new BatchSubscriber<>(BATCH_SIZE, sink)));
    }
}

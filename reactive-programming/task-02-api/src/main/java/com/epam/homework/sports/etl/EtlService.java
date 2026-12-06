package com.epam.homework.sports.etl;

import com.epam.homework.sports.sport.Sport;
import com.epam.homework.sports.sport.SportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class EtlService {

    private static final Logger log = LoggerFactory.getLogger(EtlService.class);

    private final WikidataClient client;
    private final SportRepository repository;

    public EtlService(WikidataClient client, SportRepository repository) {
        this.client = client;
        this.repository = repository;
    }

    /** Extract (Wikidata) -> Transform (name -> Sport) -> Load (reactive repository). Skips names already stored. */
    public Flux<Sport> run() {
        return client.fetchSportNames()
                .distinct()
                .map(Sport::ofName)
                .concatMap(sport -> repository.existsByName(sport.name())
                        .filter(exists -> !exists)
                        .flatMap(exists -> repository.save(sport)))
                .doOnNext(saved -> log.info("Saved sport {}", saved));
    }
}

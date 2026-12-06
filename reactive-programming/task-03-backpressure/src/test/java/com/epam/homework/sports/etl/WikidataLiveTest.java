package com.epam.homework.sports.etl;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test against the real query.wikidata.org. Off by default (public service, network needed):
 * {@code mvn verify -Dwikidata.live=true}.
 */
@SpringBootTest
@ActiveProfiles("test")
@EnabledIfSystemProperty(named = "wikidata.live", matches = "true")
class WikidataLiveTest {

    @Autowired
    WikidataClient client;

    @Test
    void realEndpointReturnsEnoughSportsForSeveralBatches() {
        List<String> names = client.fetchSportNames().collectList().block(Duration.ofSeconds(60));

        assertThat(names).hasSizeGreaterThan(40).allSatisfy(name -> assertThat(name).isNotBlank());
    }
}

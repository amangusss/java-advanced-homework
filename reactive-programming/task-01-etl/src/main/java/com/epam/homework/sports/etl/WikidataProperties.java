package com.epam.homework.sports.etl;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("etl.wikidata")
public record WikidataProperties(String baseUrl, String path, String userAgent, String query) {
}

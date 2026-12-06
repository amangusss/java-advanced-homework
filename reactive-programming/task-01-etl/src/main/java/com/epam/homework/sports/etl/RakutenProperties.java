package com.epam.homework.sports.etl;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("etl.rakuten")
public record RakutenProperties(String baseUrl, String path, String applicationId, String keyword, int hits) {
}

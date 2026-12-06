package com.epam.homework.sports.etl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Setup class: runs the ETL once on startup. */
@Component
@ConditionalOnProperty(name = "etl.enabled", havingValue = "true")
public class EtlSetup implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EtlSetup.class);

    private final EtlService etlService;
    private final RakutenProperties properties;

    public EtlSetup(EtlService etlService, RakutenProperties properties) {
        this.etlService = etlService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(properties.applicationId())) {
            log.warn("RAKUTEN_APPLICATION_ID is not set, ETL skipped");
            return;
        }
        etlService.run()
                .count()
                .doOnSuccess(count -> log.info("ETL finished, {} new sports saved", count))
                .doOnError(e -> log.error("ETL failed", e))
                .onErrorComplete()
                .block();
    }
}

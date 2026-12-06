package com.epam.homework.sports.etl;

import org.reactivestreams.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.BaseSubscriber;
import reactor.core.publisher.MonoSink;

/**
 * Pulls elements from upstream in batches: request(batchSize), then batchSize x onNext, then request(batchSize) again.
 * Completes the given sink with the number of processed elements.
 */
class BatchSubscriber<T> extends BaseSubscriber<T> {

    private static final Logger log = LoggerFactory.getLogger(BatchSubscriber.class);

    private final int batchSize;
    private final MonoSink<Long> sink;
    private long total;
    private int inBatch;

    BatchSubscriber(int batchSize, MonoSink<Long> sink) {
        this.batchSize = batchSize;
        this.sink = sink;
    }

    @Override
    protected void hookOnSubscribe(Subscription subscription) {
        log.info("onSubscribe: request({})", batchSize);
        request(batchSize);
    }

    @Override
    protected void hookOnNext(T value) {
        total++;
        inBatch++;
        log.info("onNext #{} (batch position {}/{}): {}", total, inBatch, batchSize, value);
        if (inBatch == batchSize) {
            inBatch = 0;
            log.info("batch of {} done: request({})", batchSize, batchSize);
            request(batchSize);
        }
    }

    @Override
    protected void hookOnComplete() {
        log.info("onComplete after {} elements", total);
        sink.success(total);
    }

    @Override
    protected void hookOnError(Throwable throwable) {
        sink.error(throwable);
    }

    @Override
    protected void hookOnCancel() {
        sink.success(total);
    }
}

package com.epam.homework.sports.sport;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
public class SportHandler {

    private final SportRepository repository;

    public SportHandler(SportRepository repository) {
        this.repository = repository;
    }

    /** POST /api/v1/sport/{sportName}: 201 with the created sport, 409 if the name is taken. */
    public Mono<ServerResponse> create(ServerRequest request) {
        String name = request.pathVariable("sportName").strip();
        if (name.isEmpty()) {
            return problem(HttpStatus.BAD_REQUEST, "Sport name must not be blank");
        }
        return repository.existsByName(name)
                .flatMap(exists -> exists
                        ? Mono.<Sport>error(new SportAlreadyExistsException(name))
                        : repository.save(Sport.ofName(name)))
                // two concurrent requests can both pass existsByName; the unique constraint catches the loser
                .onErrorMap(DuplicateKeyException.class, e -> new SportAlreadyExistsException(name))
                .flatMap(saved -> ServerResponse
                        .created(request.uriBuilder().build())
                        .bodyValue(saved))
                .onErrorResume(SportAlreadyExistsException.class,
                        e -> problem(HttpStatus.CONFLICT, e.getMessage()));
    }

    /** GET /api/v1/sport?q=...: sports whose name contains q (case-insensitive); all sports when q is absent. */
    public Mono<ServerResponse> search(ServerRequest request) {
        String q = request.queryParam("q").map(String::strip).orElse("");
        var sports = q.isEmpty() ? repository.findAll() : repository.findByNameContainingIgnoreCase(q);
        return ServerResponse.ok().body(sports, Sport.class);
    }

    private static Mono<ServerResponse> problem(HttpStatus status, String detail) {
        return ServerResponse.status(status).bodyValue(ProblemDetail.forStatusAndDetail(status, detail));
    }
}

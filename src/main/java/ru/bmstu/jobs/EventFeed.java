package ru.bmstu.jobs;

import java.time.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.*;
import reactor.core.scheduler.Schedulers;
import static org.springframework.http.HttpStatus.*;

@Service
public class EventFeed {
    private static final int PAGE_SIZE = 100;
    private static final Duration POLL_DELAY = Duration.ofSeconds(1);
    private final JdbcTemplate db;

    public EventFeed(JdbcTemplate db) {
        this.db = db;
    }

    // В SQL подставляются только фиксированные имена из перечисления.
    public enum Scope {
        VACANCY("vacancies", "vacancy_id"),
        CANDIDATE("candidates", "candidate_id");

        final String table;
        final String column;

        Scope(String table, String column) {
            this.table = table;
            this.column = column;
        }
    }

    public record Update(long seq, String type, long applicationId, long vacancyId,
                         long candidateId, Instant occurredAt) {}

    private Mono<Void> check(Scope scope, long id, long after) {
        return Mono.fromRunnable(() -> {
            if (after < 0) throw new ResponseStatusException(BAD_REQUEST, "Отрицательный курсор");
            String sql = "select count(*) from " + scope.table + " where id=?";
            if (db.queryForObject(sql, Long.class, id) == 0) {
                throw new ResponseStatusException(NOT_FOUND, "Объект не найден");
            }
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    private Mono<List<Update>> read(Scope scope, long id, long cursor) {
        // JDBC блокирует поток. В пуле Reactor выполняется только запрос, без ожидания таймера.
        return Mono.fromCallable(() -> db.query("""
                select seq, event_type, application_id, vacancy_id, candidate_id, occurred_at
                  from catalog_events where %s = ? and seq > ?
                 order by seq limit ?
                """.formatted(scope.column), (rs, row) -> new Update(
                        rs.getLong(1), rs.getString(2), rs.getLong(3),
                        rs.getLong(4), rs.getLong(5), rs.getTimestamp(6).toInstant()),
                id, cursor, PAGE_SIZE)).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<List<Update>> page(Scope scope, long id, long after) {
        return check(scope, id, after).then(read(scope, id, after));
    }

    public Flux<ServerSentEvent<Update>> stream(Scope scope, long id, long after) {
        return check(scope, id, after).thenMany(Flux.defer(() -> {
            // Отдельная позиция для каждого подписчика. Следующее чтение начинается после предыдущего.
            var cursor = new AtomicLong(after);
            return Flux.defer(() -> read(scope, id, cursor.get()).flatMapMany(batch -> {
                if (batch.isEmpty()) {
                    return Flux.just(ServerSentEvent.<Update>builder().comment("keep-alive").build());
                }
                return Flux.fromIterable(batch).map(update -> {
                    cursor.set(update.seq());
                    return ServerSentEvent.builder(update).id(Long.toString(update.seq()))
                            .event(update.type()).build();
                });
            })).repeatWhen(completed -> completed.delayElements(POLL_DELAY));
        }));
    }
}

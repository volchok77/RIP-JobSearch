package ru.bmstu.jobs.recruitment;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.*;
import ru.bmstu.jobs.EventFeed;
import ru.bmstu.jobs.EventFeed.Update;
import static ru.bmstu.jobs.EventFeed.Scope.CANDIDATE;

@RestController
@RequestMapping("/api/candidates/{id}/events")
class CandidateFeedController {
    private final EventFeed feed;

    CandidateFeedController(EventFeed feed) {
        this.feed = feed;
    }

    @GetMapping
    Mono<List<Update>> history(@PathVariable long id, @RequestParam(defaultValue = "0") long after) {
        return feed.page(CANDIDATE, id, after);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<ServerSentEvent<Update>> stream(@PathVariable long id,
            @RequestParam(defaultValue = "0") long after,
            @RequestHeader(value = "Last-Event-ID", defaultValue = "0") long last) {
        return feed.stream(CANDIDATE, id, after < 0 || last < 0 ? -1 : Math.max(after, last));
    }
}

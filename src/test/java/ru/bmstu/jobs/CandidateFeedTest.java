package ru.bmstu.jobs;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;
import static org.junit.jupiter.api.Assertions.*;
import static ru.bmstu.jobs.EventFeed.Scope.CANDIDATE;

class CandidateFeedTest extends ApiTestSupport {
    @Autowired EventFeed feed;

    @Test void liveSubscriberSeesOnlyOwnEvents() throws Exception {
        long job = create("vacancies", vacancy(create("companies", COMPANY), "ACTIVE"));
        long person = create("candidates", RecruitmentTest.CANDIDATE);
        long other = create("candidates", RecruitmentTest.CANDIDATE);
        StepVerifier.create(feed.stream(CANDIDATE, person, 0))
                .assertNext(event -> assertEquals("keep-alive", event.comment()))
                .then(() -> {
                    try {
                        for (long id : new long[]{other, person}) {
                            create("applications", "{\"candidateId\":" + id + ",\"vacancyId\":" + job + "}");
                        }
                    } catch (Exception e) {
                        throw new AssertionError(e);
                    }
                })
                .thenConsumeWhile(event -> event.data() == null)
                .assertNext(event -> {
                    assertEquals(person, event.data().candidateId());
                    assertEquals("ApplicationSubmitted", event.event());
                })
                .thenCancel().verify(Duration.ofSeconds(30));
    }

    @Test void rejectUnknownCandidateAndNegativeCursor() {
        StepVerifier.create(feed.page(CANDIDATE, -1, 0))
                .expectErrorMatches(e -> e instanceof ResponseStatusException r && r.getStatusCode().value() == 404)
                .verify(Duration.ofSeconds(5));
        StepVerifier.create(feed.stream(CANDIDATE, 1, -1))
                .expectErrorMatches(e -> e instanceof ResponseStatusException r && r.getStatusCode().value() == 400)
                .verify(Duration.ofSeconds(5));
    }
}

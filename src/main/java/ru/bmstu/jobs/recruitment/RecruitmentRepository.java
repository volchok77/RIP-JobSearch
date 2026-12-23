package ru.bmstu.jobs.recruitment;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

record Candidate(long id, String name, String email, List<String> skills) {}
record Application(long id, long candidateId, long vacancyId, String letter,
                   Instant submittedAt, State status) {}
enum State { SUBMITTED, REVIEWED }

@Repository
class RecruitmentRepository {
    private final Map<Long, Candidate> candidates = new ConcurrentHashMap<>();
    private final Map<Long, Application> applications = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();

    long nextId() { return ids.incrementAndGet(); }
    void save(Candidate candidate) { candidates.put(candidate.id(), candidate); }
    void save(Application application) { applications.put(application.id(), application); }
    boolean hasCandidate(long id) { return candidates.containsKey(id); }
    Optional<Application> find(long id) { return Optional.ofNullable(applications.get(id)); }

    List<Application> byCandidate(long id) {
        return applications.values().stream().filter(a -> a.candidateId() == id)
                .sorted(Comparator.comparingLong(Application::id)).toList();
    }
}

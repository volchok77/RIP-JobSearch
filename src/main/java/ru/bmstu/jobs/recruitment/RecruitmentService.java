package ru.bmstu.jobs.recruitment;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.bmstu.jobs.catalog.CatalogService;
import static org.springframework.http.HttpStatus.*;
import static ru.bmstu.jobs.recruitment.RecruitmentDto.*;

@Service
class RecruitmentService {
    private final RecruitmentRepository repo;
    private final CatalogService catalog;

    RecruitmentService(RecruitmentRepository repo, CatalogService catalog) {
        this.repo = repo;
        this.catalog = catalog;
    }

    CandidateResponse register(CandidateRequest input) {
        var c = new Candidate(repo.nextId(), input.name(), input.email(), List.copyOf(input.skills()));
        repo.save(c);
        return new CandidateResponse(c.id(), c.name(), c.email(), c.skills());
    }

    private void checkCandidate(long id) {
        if (!repo.hasCandidate(id)) throw new ResponseStatusException(NOT_FOUND, "Кандидат не найден");
    }

    ApplicationResponse submit(ApplicationRequest input) {
        checkCandidate(input.candidateId());
        // Закрытие вакансии и подача отклика используют один монитор в рамках одной JVM.
        synchronized (catalog) {
            catalog.requireActive(input.vacancyId());
            if (repo.byCandidate(input.candidateId()).stream()
                    .anyMatch(a -> a.vacancyId() == input.vacancyId())) {
                throw new ResponseStatusException(CONFLICT, "Отклик уже отправлен");
            }
            var application = new Application(repo.nextId(), input.candidateId(), input.vacancyId(),
                    input.letter(), Instant.now(), State.SUBMITTED);
            repo.save(application);
            return response(application);
        }
    }

    ApplicationResponse find(long id) {
        return response(repo.find(id).orElseThrow(() ->
                new ResponseStatusException(NOT_FOUND, "Отклик не найден")));
    }

    List<ApplicationResponse> history(long id) {
        checkCandidate(id);
        return repo.byCandidate(id).stream().map(this::response).toList();
    }

    ApplicationResponse review(long id) {
        var a = find(id);
        var reviewed = new Application(id, a.candidateId(), a.vacancyId(), a.letter(),
                a.submittedAt(), State.REVIEWED);
        repo.save(reviewed);
        return response(reviewed);
    }

    private ApplicationResponse response(Application a) {
        return new ApplicationResponse(a.id(), a.candidateId(), a.vacancyId(), a.letter(),
                a.submittedAt(), a.status());
    }
}

package ru.bmstu.jobs.recruitment;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import static org.springframework.http.HttpStatus.CREATED;
import static ru.bmstu.jobs.recruitment.RecruitmentDto.*;

@RestController
@RequestMapping("/api")
class RecruitmentController {
    private final RecruitmentService service;

    RecruitmentController(RecruitmentService service) {
        this.service = service;
    }

    @PostMapping("/candidates")
    @ResponseStatus(CREATED)
    CandidateResponse register(@Valid @RequestBody CandidateRequest input) {
        return service.register(input);
    }

    @PostMapping("/applications")
    @ResponseStatus(CREATED)
    ApplicationResponse submit(@Valid @RequestBody ApplicationRequest input) {
        return service.submit(input);
    }

    @GetMapping("/applications/{id}")
    ApplicationResponse find(@PathVariable long id) {
        return service.find(id);
    }

    @GetMapping("/candidates/{id}/applications")
    List<ApplicationResponse> history(@PathVariable long id) {
        return service.history(id);
    }

    @PatchMapping("/applications/{id}/review")
    ApplicationResponse review(@PathVariable long id) {
        return service.review(id);
    }
}

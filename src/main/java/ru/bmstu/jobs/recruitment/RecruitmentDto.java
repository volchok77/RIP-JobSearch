package ru.bmstu.jobs.recruitment;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

final class RecruitmentDto {
    record CandidateRequest(@NotBlank String name, @NotBlank @Email String email,
                            @NotEmpty List<@NotBlank String> skills) {}
    record CandidateResponse(long id, String name, String email, List<String> skills) {}
    record ApplicationRequest(@NotNull @Positive Long candidateId, @NotNull @Positive Long vacancyId,
                              @Size(max = 3000) String letter) {}
    record ApplicationResponse(long id, long candidateId, long vacancyId, String letter,
                               Instant submittedAt, State status) {}
}

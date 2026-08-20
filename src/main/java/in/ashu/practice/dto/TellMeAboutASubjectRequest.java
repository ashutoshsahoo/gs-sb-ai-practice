package in.ashu.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record TellMeAboutASubjectRequest(

        @Schema(description = "Query subject", example = "India Elections")
        @NotBlank
        String subject,

        @Schema(description = "Requested persons age", example = "19")
        @Positive
        int age) {
}

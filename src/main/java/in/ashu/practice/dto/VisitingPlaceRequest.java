package in.ashu.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record VisitingPlaceRequest(
        @Schema(description = "Country Name", example = "India")
        @NotBlank
        String country) {
}

package in.ashu.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record AiEmbeddingRequest(
        @Schema(description = "Message Text", example = "I am an random string!")
        @NotBlank
        String message) {
}

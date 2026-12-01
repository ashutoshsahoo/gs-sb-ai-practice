package in.ashu.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record RagSearchRequest(
        @Schema(description = "Query Text", example = "How can Java applications integrate with large language models?")
        @NotBlank
        String query,

        @Schema(description = "Filter Expression", example = "author == 'ashutosh' && article_type == 'technical'")
        String filterExpression) {
}

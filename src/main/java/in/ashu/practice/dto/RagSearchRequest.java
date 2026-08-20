package in.ashu.practice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record RagSearchRequest(
        @Schema(description = "Query Text", example = "The World")
        @NotBlank
        String query,

        @Schema(description = "Filter Expression", example = "author in ['john', 'jill'] && article_type == 'blog'")
        @NotBlank
        String filterExpression) {
}

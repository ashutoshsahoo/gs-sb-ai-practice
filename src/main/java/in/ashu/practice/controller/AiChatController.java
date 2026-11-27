package in.ashu.practice.controller;

import in.ashu.practice.dto.AiEmbeddingRequest;
import in.ashu.practice.dto.RagSearchRequest;
import in.ashu.practice.dto.TellMeAboutASubjectRequest;
import in.ashu.practice.dto.VisitingPlaceRequest;
import in.ashu.practice.stock.StockTool;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.chat.prompt.SystemPromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(path = "/api/ai")
@RequiredArgsConstructor
@Slf4j

@OpenAPIDefinition(
        info = @Info(title = "AI Chat API", version = "1.0.0"),
        tags = {
                @Tag(name = "tell-a-joke"),
                @Tag(name = "tell-about-a-subject"),
                @Tag(name = "find-places-to-visit"),
                @Tag(name = "fetch-stock-price"),
                @Tag(name = "ai-vector-embedding"),
                @Tag(name = "rag-vector-db-search")
        }
)
public class AiChatController {

    /**
     * Only return results with score >= 0.7
     */
    private static final double SIMILARITY_THRESHOLD = 0.7;

    @Value("classpath:/prompts/system-message-01.st")
    private Resource promptSystemMessage;

    private final ChatClient chatClient;

    private final StockTool stockTool;

    private final EmbeddingModel embeddingModel;

    private final VectorStore vectorStore;

    @Operation(summary = "Tells a joke", description = "Fetch a joke from AI", tags = "tell-a-joke")
    @GetMapping(path = "/chat/joke")
    public String tellMeAJoke() {
        String response = chatClient.prompt("Tell me a joke").call().content();
        log.info("Response from AI={}", response);
        return response;
    }

    @Operation(summary = "Tells about a subject", description = "Fetch details about a topic based on user's age.", tags = "tell-about-a-subject")
    @PostMapping(path = "/chat/ask-about-subject")
    public String tellMeAboutASubject(@Valid @RequestBody TellMeAboutASubjectRequest request) {
        PromptTemplate promptTemplate = new PromptTemplate("""
                Tell me about {subject}. Explain if I am {age} years old.
                Limit the response to 100 words. Avoid response text styling.
                """);
        Prompt prompt = promptTemplate.create(Map.of("subject", request.subject(), "age", request.age()));
        String response = chatClient.prompt(prompt).call().content();
        log.info("Response from AI={}", response);
        return response;
    }


    @Operation(summary = "Find places to Visit",
            description = "Five most visited places of a country. This adds a System prompt along with the user request.",
            tags = "find-places-to-visit")
    @PostMapping(path = "/chat/find-places")
    public String findPlaces(@Valid @RequestBody VisitingPlaceRequest request) {
        //1. Template from user message
        String userText = """
                    Tell me about five most famous tourist spots in {country}.
                    Write at least a sentence for each spot.
                """;

        PromptTemplate userPromptTemplate = new PromptTemplate(userText);
        Message userMessage = userPromptTemplate.createMessage(Map.of("country", request.country()));

        //2. Template for system message
        SystemPromptTemplate systemPromptTemplate = new SystemPromptTemplate(promptSystemMessage);
        Message systemMessage = systemPromptTemplate.createMessage(Map.of("name", "Alexa"));

        //3. Prompt message containing user and system messages
        Prompt prompt = new Prompt(List.of(userMessage, systemMessage));

        //4. API invocation and result extraction
        String response = chatClient.prompt(prompt).call().content();
        log.info("Response from AI={}", response);
        return response;
    }


    @Operation(summary = "Fetch Stock Price", description = "Fetch Stock price. This adds a Function calling along with the user request.", tags = "fetch-stock-price")
    @PostMapping(path = "/chat/fetch-stock-price")
    public String getPriceByStockName(
            @Parameter(name = "stockName", description = "Stock Name", required = true, example = "Microsoft")
            @RequestParam(name = "stockName")
            String stockName) {
        var userPromptTemplate = "Get the latest price for {stockName}.";
        return chatClient.prompt()
                .user(userSpec -> userSpec
                        .text(userPromptTemplate)
                        .param("stockName", stockName)
                )
                .tools(stockTool)
                .call()
                .content();
    }


    @Operation(summary = "AI Vector Embedding", description = "Generate Vector Embedding for a text string using AI.", tags = "ai-vector-embedding")
    @PostMapping(path = "/embed")
    public Map<String, EmbeddingResponse> embed(@Valid @RequestBody AiEmbeddingRequest request) {
        EmbeddingResponse embeddingResponse = this.embeddingModel.embedForResponse(List.of(request.message()));
        return Map.of("embedding", embeddingResponse);
    }


    @Operation(summary = "RAG-Vector DB Search", description = "Search using PgVector", tags = "rag-vector-db-search")
    @PostMapping(path = "search-similar-text")
    public List<Document> ragSearch(@Valid @RequestBody RagSearchRequest request) {
        // use the text expression language
        List<Document> documents = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(request.query())
                        .topK(1)
                        .similarityThreshold(SIMILARITY_THRESHOLD)
                        .filterExpression(request.filterExpression())
                        .build());

        // programmatically using the Filter.Expression DSL:
        /*
        FilterExpressionBuilder b = new FilterExpressionBuilder();

        vectorStore.similaritySearch(SearchRequest.builder()
            .query("The World")
            .topK(1)
            .similarityThreshold(SIMILARITY_THRESHOLD)
            .filterExpression(b.and(
                b.in("author","john", "jill"),
                b.eq("article_type", "blog")).build()).build());
        */
        log.info("RAG search results count={} ", documents.size());
        log.debug("RAG search results={} ", documents);
        return documents;
    }


}

package in.ashu.practice.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class PgVectorDataLoadClr implements CommandLineRunner {

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        // 1. Clear existing vectors (default table name is vector_store)
        jdbcTemplate.execute("TRUNCATE TABLE vector_store");

        List<Document> documents = List.of(
                new Document("The World is Big and Salvation Lurks Around the Corner", Map.of("author", List.of("john", "jill"), "article_type", "blog")),
                new Document("Spring AI simplifies the development of AI applications using Java, LLMs, and vector databases.", Map.of("article_type", "technical", "author", "ashutosh")),
                new Document("PgVector enables efficient similarity search by storing and indexing high-dimensional embeddings in PostgreSQL.", Map.of("article_type", "technical", "author", "john")),
                new Document("Retrieval Augmented Generation combines relevant external knowledge with large language models to generate accurate responses.", Map.of("article_type", "technical", "author", "jill")),
                new Document("Redis provides an in-memory data store that supports caching, distributed locks, and low-latency application access.", Map.of("article_type", "technical", "author", "ashutosh"))
        );

        // 2. Add the documents to PGVector
        vectorStore.add(documents);

        // Retrieve documents similar to a query
        List<Document> results = vectorStore.similaritySearch(SearchRequest.builder().query("Spring").topK(1).build());
        log.debug("RAG Search results={}", results);
    }
}

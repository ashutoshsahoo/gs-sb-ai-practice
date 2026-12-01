# Spring Boot AI

## Run application

* Start PostgreSQL Server with PgVector

```shell
docker compose -f pgvector-docker-compose.yaml up -d
```

```shell
gradle clean bootRun
```

Use [Swagger UI](http://localhost:8080/swagger-ui/index.html) to access the API endpoints and test the application.

## API Endpoints

All endpoints are rooted at `/api/ai`.

### `GET /api/ai/chat/joke`

Tells a joke.

- Simplest possible endpoint — no request body or parameters
- Sends a fixed `"Tell me a joke"` prompt straight to the chat model
- Returns the raw AI response as plain text
- Good starting point for wiring up a `ChatClient`

### `POST /api/ai/chat/ask-about-subject`

Explains a subject, tailored to the requester's age.

- Request body: `{ "subject": "India Elections", "age": 19 }`
- Demonstrates a `PromptTemplate` with multiple placeholders (`subject`, `age`)
- Instructs the model to limit the response to 100 words with no text styling
- Both fields are validated (`subject` non-blank, `age` positive)

### `POST /api/ai/chat/find-places`

Lists the five most famous tourist spots in a country.

- Request body: `{ "country": "India" }`
- Combines a **user message** (built from a `PromptTemplate`) with a **system message** loaded from
  `prompts/system-message-01.st`
- Shows how to construct a multi-message `Prompt` (system + user) instead of a single string
- Returns at least one sentence per tourist spot

### `POST /api/ai/chat/fetch-stock-price`

Fetches the latest price for a given stock name.

- Query param: `stockName` (e.g. `Microsoft`)
- Demonstrates **function/tool calling** — the model decides to invoke `StockTool.priceByStockName`
- `StockTool` delegates to an in-memory `StockService` (stubbed data for `Google`, `Microsoft`, `Nvidia`)
- Returns `-1.0` for unknown stock names

### `POST /api/ai/embed`

Generates a vector embedding for a piece of text.

- Request body: `{ "message": "I am an random string!" }`
- Uses the configured `EmbeddingModel` to convert text into a vector
- Returns the full `EmbeddingResponse` wrapped as `{ "embedding": ... }`
- Useful for inspecting embeddings independently of the RAG search flow

### `POST /api/ai/search-similar-text`

Performs a similarity (RAG) search against the PgVector store.
Read [vector-search-and-similarity-search-rag.md](vector-search-and-similarity-search-rag.md) for better understanding
of vector search.

- Request body: `{ "query": "The World", "filterExpression": "author in ['john', 'jill'] && article_type == 'blog'" }`
- Runs `vectorStore.similaritySearch(...)` with `topK = 1` and a similarity threshold of `0.7`
- `filterExpression` uses Spring AI's metadata filter expression language
- Returns matching `Document`s from the vector store (requires the PgVector container to be running and pre-loaded with
  data)

## Cleanup

* Stop Application

Press Ctrl+C to stop the application. Stop the PostgreSQL database using following command.

```shell
docker compose -f pgvector-docker-compose.yaml down -v
```

## Reference

- [AI Concepts](https://docs.spring.io/spring-ai/reference/concepts.html)
- [Spring AI](https://spring.io/projects/spring-ai)
- [Spring AI by HowToDoInJava](https://howtodoinjava.com/spring-ai/)
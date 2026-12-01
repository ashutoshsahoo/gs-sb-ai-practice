# Vector Search and Similarity Search: Fundamentals for RAG

## 1. Overview

Vector search is a retrieval technique that finds items by comparing
numerical representations of their meaning rather than relying only on
exact word matches.

In a Retrieval-Augmented Generation (RAG) application, the typical flow
is:

1. Split source material into documents or chunks.
2. Generate an embedding (a numerical vector) for each document using
   an embedding model.
3. Store the document text, metadata, and embedding in a vector
   database such as PostgreSQL with the `pgvector` extension.
4. Convert a user's query into an embedding using the same compatible
   embedding model.
5. Compare the query embedding with stored document embeddings.
6. Return the most relevant documents as context for the LLM.

**Important:** The embedding model and its configuration used for
ingestion and query embedding must be compatible. Matching vector
dimensions alone does not guarantee that vectors from different
embedding models are comparable.

## 2. What is an embedding?

An embedding is a list of numbers that represents text in a
high-dimensional vector space.

For illustration only, imagine these simplified vectors:

``` text
"Java application"       -> [0.2, 0.8, 0.1]
"Java software system"   -> [0.3, 0.7, 0.1]
"Banana smoothie"        -> [0.9, 0.1, 0.8]
```

Real embedding vectors usually have many more dimensions. Texts with
related meanings often have vectors that are closer under the selected
distance metric.

An embedding is not a keyword index. The model encodes information from
the input text into a vector, so vector search can retrieve conceptually
related content even when the wording differs.

## 3. Vector search versus keyword search

### Keyword search

Keyword search looks for matching terms or tokens. For example, a search
for `The World` can find a document containing those words.

PostgreSQL Full-Text Search is one option for lexical search.

### Vector search

Vector search compares embeddings. For example, the query:

> How can Java applications integrate with large language models?

may retrieve a document about Spring AI because the concepts are
related, even if the document uses different wording.

### Hybrid search

Hybrid search combines lexical retrieval and vector retrieval. It is
useful when a RAG application must handle both semantic questions and
exact identifiers, product codes, API names, or technical terms.

## 4. Similarity and distance

A vector database ranks stored vectors according to a distance or
similarity measure.

Common measures include:

- **Cosine distance / cosine similarity:** Compares the angle between
  vectors. Often used for text embeddings.
- **Euclidean distance (L2):** Measures straight-line distance between
  vectors.
- **Inner product:** Measures the dot product of two vectors;
  interpretation depends on vector normalization and the database
  configuration.

Do not treat a distance and a similarity score as interchangeable. Their
direction and conversion depend on the selected metric and
implementation.

### Cosine distance and similarity in this example

The earlier PgVector result showed:

``` json
{
  "distance": 0.57719916,
  "score": 0.4228008387938232
}
```

For the cosine-distance convention used in this result:

``` text
similarity score = 1 - cosine distance
                  = 1 - 0.57719916
                  = 0.42280084
```

A smaller cosine distance means the vectors are closer. The
corresponding cosine similarity is higher.

**Why did `The World` receive a score of about `0.4228`?**

The stored document was:

> The World is Big and Salvation Lurks Around the Corner

The query contains an exact phrase from the document, but vector
similarity is not an exact substring or keyword-match score. The
embedding model represents the query and the complete document as
vectors. Their vector relationship determines the score. A short query
and a longer sentence can therefore have a moderate score even when some
words overlap.

If exact phrase matching matters, consider combining vector search with
keyword search.

## 5. Sample dataset

Use the following five documents to validate a basic retrieval
implementation.

| ID | Document content                                                                                                               | Metadata                                    |
|:---|:-------------------------------------------------------------------------------------------------------------------------------|:--------------------------------------------|
| D1 | The World is Big and Salvation Lurks Around the Corner.                                                                        | `article_type=blog`, `author=[john,jill]`     |
| D2 | Spring AI simplifies the development of AI applications using Java, LLMs, and vector databases.                                | `article_type=technical`, `author=ashutosh` |
| D3 | PgVector enables efficient similarity search by storing and indexing high-dimensional embeddings in PostgreSQL.                | `article_type=technical`, `author=john`     |
| D4 | Retrieval Augmented Generation combines relevant external knowledge with large language models to generate accurate responses. | `article_type=blog`, `author=jill`          |
| D5 | Redis provides an in-memory data store that supports caching, distributed locks, and low-latency application access.           | `article_type=technical`, `author=ashutosh` |

Store each document's text, metadata, and embedding in PgVector.
Generate document embeddings with the embedding model configured for
your application.

## 6. Retrieval test queries

Run these five queries against the dataset. The expected document is the
manually identified relevant result; actual ranking and score must be
measured using your configured embedding model.

| Query ID | Query                                                               | Expected relevant document | What it tests                                                                |
|:---------|:--------------------------------------------------------------------|:---------------------------|:-----------------------------------------------------------------------------|
| Q1       | `The World`                                                         | D1                         | Exact phrase overlap; illustrates that vector search is not keyword matching |
| Q2       | `How can Java applications integrate with large language models?`   | D2                         | Semantic retrieval with different wording                                    |
| Q3       | `How does PostgreSQL perform vector similarity searches?`           | D3                         | Technical concept retrieval                                                  |
| Q4       | `How can an LLM use external documents to improve answer accuracy?` | D4                         | Conceptual retrieval for RAG                                                 |
| Q5       | `Which technology provides fast in-memory caching?`                 | D5                         | Semantic retrieval combined with metadata filtering                          |

### Q5 metadata filter

The D5 metadata is:

``` json
{
  "article_type": "technical",
  "author": "ashutosh"
}
```

Use this filter expression:

``` java
"article_type == 'technical' && author == 'ashutosh'"
```

This should restrict eligible documents to those whose metadata matches
both conditions. Similarity ranking is then applied to the eligible
documents.

## 7. Spring AI similarity search

A simple baseline query with Spring AI is:

``` java
List<Document> documents = vectorStore.similaritySearch(
        SearchRequest.builder()
                .query(request.query())
                .topK(5)
                .build()
);
```

For a threshold and metadata filter:

``` java
List<Document> documents = vectorStore.similaritySearch(
        SearchRequest.builder()
                .query(request.query())
                .topK(5)
                .similarityThreshold(0.4)
                .filterExpression(
                        "article_type == 'technical' && author == 'ashutosh'"
                )
                .build()
);
```

Use the exact builder API supported by the Spring AI version in your
project. In this example, `topK(5)` asks for up to five nearest matching
documents. A metadata filter restricts the candidate set, while the
similarity threshold excludes results that do not meet the configured
minimum similarity.

### What does `topK` do?

`topK(5)` requests up to five nearest documents. It does not guarantee
that five documents will be returned: there may be fewer eligible
documents, or filtering and thresholding may exclude candidates.

### What does `similarityThreshold` do?

The threshold is a minimum similarity score in the Spring AI search
request, not a raw PgVector distance. Documents below it are excluded.

For the observed cosine-distance result:

| Cosine distance | Similarity score (`1 - distance`) | Threshold 0.7 |
|-----------------|-----------------------------------|---------------|
| 0.465524        | 0.534476                          | Excluded      |
| 0.525806        | 0.474194                          | Excluded      |
| 0.577199        | 0.422801                          | Excluded      |

This explains why the initial threshold of `0.7` returned no documents
even though the database contained three records.

With a threshold of `0.0`, all three were returned because none was
excluded by the minimum-similarity condition. Other constraints, such as
metadata filters, can still reduce the result set.

**Do not choose a production threshold based on this tiny sample.**
Score distributions depend on the embedding model, model configuration,
document chunking, query style, corpus, and distance metric. Tune the
threshold using representative queries with judged relevance.

## 8. Understanding the two filtering stages

Keep metadata filtering and semantic thresholding conceptually separate:

1. **Metadata filter:** Selects documents based on structured
   attributes, such as `article_type`, `author`, tenant, language, or
   access scope.
2. **Similarity threshold:** Removes retrieved documents whose semantic
   similarity score is below the chosen minimum.

For example:

``` java
.filterExpression(
    "article_type == 'technical' && author == 'ashutosh'"
)
.

similarityThreshold(0.4)
```

The metadata expression selects documents with the requested attributes.
The threshold then controls how semantically close the query must be to
a candidate document.

A threshold should not be lowered merely to compensate for an incorrect
metadata filter.

## 9. A practical evaluation process

For each of the five queries:

1. Run retrieval with no metadata filter and no restrictive threshold.
2. Record the returned document IDs, ranking, scores, and metadata.
3. Check whether the expected relevant document appears in the top
   results.
4. Repeat with thresholds such as `0.3`, `0.4`, `0.5`, and `0.7`.
5. Run Q5 with its metadata filter and verify that only eligible
   documents are returned.
6. Inspect unexpected results and adjust chunking, metadata, embedding
   configuration, or retrieval strategy as appropriate.

Keep a test record such as:

| Query ID | Expected document | Retrieved IDs (ranked) | Expected doc rank | Score | Relevant? |
|----------|-------------------|------------------------|-------------------|-------|-----------|
| Q1       | D1                | Fill after running     | Fill              | Fill  | Yes/No    |
| Q2       | D2                | Fill after running     | Fill              | Fill  | Yes/No    |
| Q3       | D3                | Fill after running     | Fill              | Fill  | Yes/No    |
| Q4       | D4                | Fill after running     | Fill              | Fill  | Yes/No    |
| Q5       | D5                | Fill after running     | Fill              | Fill  | Yes/No    |

## 10. Retrieval evaluation metrics

For a small initial test, use these metrics:

### Recall@K

Measures whether relevant documents appear in the first K results.

For a query with one expected relevant document:

``` text
Recall@3 = 1 if the expected document appears in the top 3
           0 otherwise
```

Across multiple queries, average the per-query recall values.

### Precision@K

Measures the fraction of the top K returned documents that are relevant.

``` text
Precision@3 = relevant documents in top 3 / 3
```

If fewer than K documents are returned, define consistently whether the
denominator is K or the number actually returned. For standard
information-retrieval evaluation, document the convention used.

### Mean Reciprocal Rank (MRR)

Measures how highly the first relevant result is ranked.

``` text
Reciprocal Rank = 1 / rank of first relevant result
MRR = average Reciprocal Rank across all queries
```

Examples:

| Rank of first relevant document | Reciprocal rank |
|---------------------------------|-----------------|
| 1                               | 1.00            |
| 2                               | 0.50            |
| 3                               | 0.33            |
| Not retrieved                   | 0.00            |

Five queries are enough to smoke-test the implementation, but not enough
to establish a reliable production threshold. Build a larger evaluation
set---perhaps 100--200 representative queries---with manually judged
relevant documents before making production decisions.

## 11. Production RAG considerations

- **Chunking:** Split long source documents into meaningful chunks.
  Very large chunks can dilute relevance; very small chunks can lose
  context.
- **Embedding consistency:** Use the same compatible embedding model
  and configuration for document and query embeddings.
- **Metadata design:** Store filterable attributes as structured
  metadata with consistent types and naming.
- **Access control:** Apply tenant and authorization filters before
  returning context. Do not rely on semantic relevance for access
  control.
- **Hybrid retrieval:** Combine vector retrieval with lexical search
  when exact identifiers, names, or phrases matter.
- **Reranking:** For more demanding use cases, retrieve a broader
  candidate set and use a reranker to improve ordering.
- **Observability:** Log query IDs, result IDs, ranks, scores,
  filters, latency, and model/configuration versions. Avoid logging
  sensitive user content unnecessarily.
- **Evaluation:** Track retrieval quality separately from the LLM's
  final answer quality.

## 12. Key takeaways

1. An embedding converts text into a numerical vector representing
   learned features of its meaning.
2. Vector search compares query and document vectors; it is not exact
   keyword matching.
3. Similarity scores depend on the embedding model, data, query, and
   distance metric.
4. In the observed cosine-distance example, `score = 1 - distance`.
5. `topK` controls the maximum number of nearest results requested.
6. `similarityThreshold` excludes results below a minimum similarity
   score.
7. Metadata filters restrict candidates using structured attributes;
   they are independent of semantic similarity.
8. Hybrid search is worth considering when both semantic relevance and
   exact keyword matching are important.
9. Select production thresholds using a representative, manually
   evaluated retrieval dataset---not a handful of examples.

------------------------------------------------------------------------

## References

- [Spring AI documentation](https://docs.spring.io/spring-ai/reference/)
- [Spring AI PgVector vector store](https://docs.spring.io/spring-ai/reference/api/vectordbs/pgvector.html)
- [pgvector project documentation](https://github.com/pgvector/pgvector)
- [Google Gemini embeddings documentation](https://ai.google.dev/gemini-api/docs/embeddings)

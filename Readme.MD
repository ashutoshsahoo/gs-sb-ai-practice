# Spring Boot AI

## Run application

* Start PostgreSQL Server with PgVector

```shell
docker compose -f pgvector-docker-compose.yaml up -d
```

```shell
gradle clean bootRun
```

Access [Swagger UI](http://localhost:8080/swagger-ui/index.html)

## Cleanup

* Stop Application

```shell
docker compose -f pgvector-docker-compose.yaml down -v
```

## Reference

- [AI Concepts](https://docs.spring.io/spring-ai/reference/concepts.html)
- [Spring AI](https://spring.io/projects/spring-ai)
- [Spring AI by HowToDoInJava](https://howtodoinjava.com/spring-ai/)
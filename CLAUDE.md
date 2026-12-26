# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

A Product REST API built step by step as a course for learning Claude Code. `readme.md` holds the lesson roadmap and the current lesson's notes. The user is working through the lessons in order, so don't build ahead of what they ask for.

The code is currently the bare Spring Initializr skeleton: no controllers, entities, or repositories exist yet.

## Commands

```bash
./mvnw spring-boot:run                                        # run the app (port 8080)
./mvnw test                                                   # all tests
./mvnw test -Dtest=ProductApiApplicationTests                 # one test class
./mvnw test -Dtest=ProductApiApplicationTests#contextLoads    # one test method
./mvnw clean package                                          # build the jar into target/
```

No linter or formatter is configured.

`pom.xml` sets `java.version` to 27, so building requires JDK 27 or newer, despite `readme.md` saying Java 17 or later.

## Architecture

- Spring Boot 4 with Web MVC, Spring Data JPA, and Bean Validation. Boot 4 uses different starter names from Boot 3: `spring-boot-starter-webmvc` (not `-web`), a separate `spring-boot-h2console` module, and per-technology test starters such as `spring-boot-starter-webmvc-test`. Check names and test-annotation packages against Boot 4 rather than Boot 3 examples.
- The base package is `com.example.product_api` (underscore, although the artifact is `product-api`). Component, entity, and repository scanning starts there, so new code must live in it or a subpackage.
- No datasource is configured, so Boot auto-configures an in-memory H2 database. Data is lost on restart.

## Structure
- Layers: controller -> service -> repository
- Packages: controller, service, repository, entity, dto, exception
## Rules
- Use constructor injection, never field injection
- Controllers accept and return DTOs, never entities
- Validate request DTOs with @Valid
- Use BigDecimal for prices
- Return 201 on create, 204 on delete, 404 if not found

## Workflow
- Run the tests after changing code
- Ask before adding a new dependency
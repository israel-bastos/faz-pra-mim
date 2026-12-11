---
name: api-conventions
description: REST API design, input DTO and response conventions for this project. Use when creating or modifying controllers, endpoints, input records or exception handling.
---

# API conventions

## Richardson maturity
Level 2: resource URIs, correct HTTP verbs and correct status codes.
Do not implement HATEOAS. Do not add links in responses, `EntityModel`, or a `spring-hateoas` dependency.

## URIs
- Use plural nouns: `/books`, `/books/{id}`.
- Do not use verbs in URIs.

## Controller mapping
Declare each resource base URI once, in a class-level `@RequestMapping`. Method annotations contain only the path complement; never repeat the base URI in methods.

```java
@RestController
@RequestMapping("/books")
public class BookController {

    @GetMapping
    public ResponseEntity<List<BookModel>> getAllBooks() { }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getOneBook(@PathVariable(value = "id") UUID id) { }

    @PostMapping
    public ResponseEntity<BookModel> saveBook(@RequestBody @Valid BookRecordDto bookRecordDto) { }
}
```

- Collection endpoints (list all, create) use bare `@GetMapping` / `@PostMapping` with no path.
- Item endpoints use only `"/{id}"`.
- When another mapping attribute is needed, use the explicit `value` form, for example `@GetMapping(value = "/{id}", version = "1")`.

## Verbs and status codes
| Action | Verb | Path | Success |
|---|---|---|---|
| List all | GET | `/books` | 200 |
| Get one | GET | `/books/{id}` | 200 / 404 |
| Create | POST | `/books` | 201 |
| Update | PUT | `/books/{id}` | 200 / 404 |
| Delete | DELETE | `/books/{id}` | 200 / 404 |
| Validation failure | — | — | 400 |

## Input DTOs
- Use Java records named `<Name>RecordDto`.
- Add Bean Validation annotations to input fields/components.

## Responses
- Do not create output DTOs; return the entity.
- Controllers return `ResponseEntity<T>` and set the status explicitly with `ResponseEntity.status(HttpStatus.X).body(...)`.
- Do not use try/catch in controllers.
- Address error handling later, when requested.

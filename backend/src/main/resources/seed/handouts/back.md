## How to use this handout
This is the vocabulary of a backend interview. Be able to draw the request flow from browser to database and explain each box.

## HTTP and REST
- Methods: `GET` reads, `POST` creates, `PUT` replaces, `PATCH` changes part, `DELETE` removes. `GET` must not change data.
- Status codes: `200` OK, `201` created, `204` no content, `400` bad request, `401` not logged in, `403` not allowed, `404` not found, `409` conflict, `500` server error.
- REST: resources as nouns (`/students/5`), HTTP methods as verbs, stateless requests, JSON bodies.
- Idempotent means repeating gives the same result. `GET`, `PUT` and `DELETE` are; `POST` is not.

## Spring Boot layers
- Controller: receives the request and returns the response. Service: business rules. Repository: talks to the database.
- Dependency injection: Spring creates the objects and passes them in, so classes stay easy to test.
- Useful annotations: `@RestController`, `@Service`, `@Repository`, `@Autowired` (or constructor injection), `@Valid`.
- Configuration lives in `application.properties`. Use environment variables for secrets.

## Databases and JPA
- An entity (`@Entity`) maps a class to a table. Spring Data repositories give `save`, `findById`, `findAll` without code.
- The N+1 problem: one query for a list, then one more for each item. Fix it with a join fetch.
- Use transactions (`@Transactional`) for work that must succeed or fail as a whole.

## Authentication and security
- Authentication is "who are you". Authorisation is "what may you do".
- Never store passwords as plain text. Store a salted hash (bcrypt).
- JWT: a signed token the client sends with each request. The server checks the signature and does not need a session.
- Validate all input on the server. Use parameterised queries to prevent SQL injection.

## Design, performance and teamwork
- Cache data that is read often and changes rarely. Add indexes for columns you search by.
- Pagination: return a page of results, not everything.
- Git: `branch`, `commit`, `pull request`, `merge`. Small commits with clear messages.
- Logging: log events and errors with a level (info, warn, error). Never log passwords or tokens.

## Placement traps checklist
- 401 versus 403.
- Why a service layer exists instead of putting logic in the controller.
- What makes an API stateless, and why that helps scaling.

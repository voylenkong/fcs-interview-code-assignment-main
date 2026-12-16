# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
I would first agree on the responsibilities of each layer, then make changes
where they solve a specific problem.

The project currently uses different ways to access the database. Store uses
Panache Active Record directly in the REST resource, for example Store.findById()
and store.persist(). Product uses a repository. Warehouse separates the REST
resource, use case, validator, port, and repository.

For code with business rules, I prefer the Warehouse approach. It is easier
to test and to understand where each part of the logic belongs. The REST resource
handles HTTP requests, the use case manages the operation and transaction,
the validator checks business rules, and the repository accesses the database.
The ports keep application operations separate from the storage implementation.

In Store, the REST resource handles requests, changes entities, and publishes
events. As this code grows, I would move the operation and transaction management
to a separate use case. This would make the HTTP layer simpler and allow other
adapters to call the same operation. For the simple Product operations,
the existing repository is enough.

I would also look at the boundary between database entities and API models.
Store and Product return JPA entities directly. If the API needs to change
independently of the database model, I would introduce DTOs and explicit mapping.
This would help prevent database changes from accidentally changing API responses.

For Store events, I would clarify the delivery requirements. AFTER_SUCCESS makes
sure the legacy call happens after a successful commit. However, an event can be
lost if the process stops between the commit and the call. If this is unacceptable,
I would suggest a transactional outbox with delivery retries and a receiver that
can safely handle the same event more than once. This is outside the current
assignment requirements.

I would make these changes in small steps, keeping the API contract stable
and checking the behavior with regression tests.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
Both approaches can work. My choice would depend on who uses the API and how
important it is to keep the contract compatible.

For Warehouse, I would keep OpenAPI-first. The contract is described separately
from the implementation, so teams can agree on request formats, responses,
and status codes before writing the code. Generating interfaces and DTOs reduces
manual work and helps keep the code and documentation consistent.

The downside is that developers need to maintain the specification, configure
the generator, and include generation in the build. OpenAPI also does not replace
business logic or its tests. Location limits and warehouse replacement rules
still need to be checked in the code.

Code-first, used by Store and Product, is simpler for small internal APIs.
Developers can write handlers directly without a separate code generation step.
However, the contract comes from resources, annotations, and models, so changes
to these need care. Generating OpenAPI documentation from the code helps keep
it up to date, but does not prevent changes that break existing clients.

For an API used by several teams or external systems, I would choose OpenAPI-first
and check contract changes during the build. For simple internal CRUD endpoints,
code-first with generated API documentation is also a reasonable choice.

In this project, I would gradually move toward a common approach. Warehouse
already uses OpenAPI. If Store and Product are also intended for other systems,
I would move them to OpenAPI-first. The reason would be the need for a clear,
stable contract, rather than just making all the code look the same.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
I would start with the main business rules and operations where an error could
cause data loss or an incorrect call to an external system.

For Warehouse, I would first test creation and replacement: the business code,
valid locations, warehouse count limits, capacity, and stock. Most of these checks
can use fast unit tests without starting the application or database. Similar
cases, such as valid and invalid capacity values, fit well into parameterized tests.

Then I would add tests with PostgreSQL to check persistence, archiving,
and transactions. For example, if creating the new warehouse during replacement
fails, the old warehouse must remain active.

For Store, the main check is that the legacy system is called only after
a successful commit. A rollback or failed commit must not trigger the call.
This needs a real transaction test, not only tests with mocked dependencies.

A few API tests would check the main requests from start to finish: the response,
HTTP status, and result in the database. For Product, basic CRUD scenarios
and error cases are enough because it has fewer business rules.

In CI, I would run fast unit tests on every change and database tests before
merging. In this project, WarehouseEndpointIT runs separately through Failsafe;
the normal verify command does not run it.
```

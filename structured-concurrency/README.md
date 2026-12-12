# Structured concurrency: executor vs `StructuredTaskScope`

A request handler fetches a user and an order in parallel. If the user lookup fails:

- with an `ExecutorService` + `Future.get()`, the order lookup **keeps running** for a result nobody reads;
- with `StructuredTaskScope`, the order lookup is **cancelled**, and both subtasks have finished before the handler returns or throws.

The tests in `HandlerTest` show both behaviours.

| File | What it shows |
|---|---|
| `ExecutorVersion.java` | The classic executor approach (leaks the second task on failure) |
| `StructuredVersion.java` | The same handler with `StructuredTaskScope.open()`, adapted from the example in JEP 543 |
| `Lookups.java` | Two fake remote calls with configurable delay/failure, plus flags recording whether `fetchOrder()` completed or was cancelled |
| `HandlerTest.java` | 3 tests: same result on success; executor leaves the task running; scope cancels it and fails fast |

## Run it

Needs **JDK 25 or later** and Maven 3.9+.

```
mvn verify
```

Expected: `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

## JDK versions

| JDK | Status of `StructuredTaskScope` | Notes |
|---|---|---|
| 21–24 | Preview with a **different API** (constructors, `ShutdownOnFailure`) | This example does not compile there |
| 25–27 | Preview: `open()`, `Joiner` | Needs `--enable-preview` (already set in `pom.xml`). On 25 a failed subtask makes `join()` throw the unchecked `StructuredTaskScope.FailedException` |
| 28 | **Final** (JEP 543), GA scheduled for March 2027 | The default `join()` throws `ExecutionException`. Once on 28, remove `--enable-preview` and set `maven.compiler.release` to 28 |

Tested on JDK 25.0.5.1 (12 December 2026).

## Sources

- [JEP 543: Structured Concurrency](https://openjdk.org/jeps/543): the final API, targeted to JDK 28
- [JDK 28 project page](https://openjdk.org/projects/jdk/28/): release schedule

---

Written with AI assistance and checked and tested by the author. MIT licensed. See [LICENSE](../LICENSE).

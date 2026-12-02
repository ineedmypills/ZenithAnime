# Zenith.App Testing & Quality Assurance Protocol

## 1. Testing Philosophy & Core Principles
Quality assurance in Zenith.App is deterministic, reproducible, and verifiable without external infrastructure.

### 1.1 Core Rules
1. **Mandatory In-Memory Fakes (Mocking Banned)**: Dynamic mocking frameworks (MockK, Mockito, Mokkery) are banned codebase-wide. Use deterministic in-memory fakes located in `:core:domain:.../testing/`.
2. **Co-Delivery Mandate**: Every new feature, repository method, store action, parser, or domain calculation must be delivered with comprehensive unit tests in the same change slice.
3. **No Compiler Bytecode Assertions**: Testing data class `copy()`, getters, `equals()`, or `hashCode()` is banned. Tests must exercise real business logic, state transitions, parsing branches, and boundary conditions.
4. **Synthetic Regression Tests (Mandatory Bug-Fix Rule)**: Every bug fix or crash resolution MUST be accompanied by a synthetic test that fails before the fix and passes cleanly after it.

---

## 2. In-Memory Fakes Standard
All tests must run without external network or OS side-effects:
- **Repositories**: Extend domain interfaces with in-memory state containers (e.g., `FakeAnimeRepository`, `FakePlayerSettingsRepository`, `FakeBookmarkRepository`).
- **Network Layer**: Utilize Ktor's `MockEngine` with canned JSON/HTML fixtures representing real and edge-case provider responses.
- **Dispatchers**: Inject `StandardTestDispatcher` and call `testScheduler.advanceUntilIdle()`.

---

## 3. MVIKotlin & Decompose Testing
Store and component tests use Turbine for reactive Flow assertion:

```kotlin
@Test
fun `when search query entered then state emits filtered results`() = runTest(testDispatcher) {
    val store = storeFactory.create()
    store.states.test {
        val initial = awaitItem()
        assertEquals("", initial.query)

        store.accept(SearchStore.Intent.UpdateQuery("Frieren"))
        testDispatcher.scheduler.advanceUntilIdle()

        val updated = awaitItem()
        assertEquals("Frieren", updated.query)
        assertTrue(updated.results.isNotEmpty())
    }
}
```

---

## 4. UI Semantics Testing (`:desktopApp`)
Desktop JVM provides high-velocity, headless testing of Compose screens via `AgentUiTestBase`:
- **Execution**: Run headless tests via `xvfb-run -a ./gradlew :desktopApp:test`.
- **Inspections**:
  - `dumpTree()` / `dumpJson()`: Full inspection of the Compose semantics tree.
  - `clickTag(tag)`: Deterministic pointer clicks on tagged UI nodes.
  - `inputText(tag, text)`: Text input into search and settings fields.
- **Failure Analysis**:
  When a test fails, read the specific XML report directly:
  `<module>/build/test-results/<testTask>/TEST-*.xml` instead of dumping hundreds of lines of Gradle output into chat.

---

## 5. In-Process QuickJS Runtime Pool Testing
Testing the portable JavaScript provider execution model (`quickjs-kt`) guarantees failure containment, resource bounds, and lifecycle determinism directly in-process:
1. **Heap Memory Limit Verification (64 MiB)**:
   - Verify `JS_SetMemoryLimit` caps the QuickJS heap strictly at 64 MiB per provider runtime.
   - Prove that DOM parsing of large HTML documents using bundled Cheerio (`htmlparser2` via `@zenith/sdk/dom`) succeeds with 15–30 MiB peak memory without premature OOM.
   - Verify that runaway heap exhaustion cleanly raises typed `DomainError.ProviderOutOfMemory` without crashing or corrupting the host application.
2. **Execution Deadline & Infinite Loop / ReDoS Preemption**:
   - Verify that `JS_SetInterruptHandler` forcibly halts non-terminating loops (`while(true)`) and catastrophic regular expression backtracking (ReDoS) when the operation deadline expires.
   - Assert that the preemption callback cleanly aborts execution and releases runtime locks without blocking the dispatcher.
3. **Thread Confinement & Concurrency Isolation**:
   - Verify that each provider runtime executes strictly on its own single-threaded dispatcher (`limitedParallelism(1)`).
   - Test concurrent provider invocations across independent runtime instances to ensure zero cross-talk, race conditions, or memory corruption.
4. **Lifecycle & Idle Auto-Cleanup**:
   - Verify that inactive provider runtimes are cleanly disposed and native resources freed after 30 seconds of inactivity.
   - Assert that subsequent requests trigger transparent, deterministic runtime recreation.

---

## 6. Mutation Testing
Critical domain calculations, parsers, and timecode matchers are verified using mutation testing:
- **Target**: Mutation score >= 80%.
- **Command**: `./gradlew mutationTest -Pdiff=true` (or `-Pall=true` for full suite).
- **Report Location**: `build/reports/mutations/mutation-report.json`.

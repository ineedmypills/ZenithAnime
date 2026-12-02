# Zenith.App Architecture Specification

## 1. Architectural Philosophy & Layering
Zenith.App is a **Kotlin Multiplatform (KMP)** application targeting **Android** and **Desktop JVM (Linux/X11/Wayland, Windows, macOS)**.

### 1.0 Engineering & Dependency Policy
- **Reliability and Maintainability**: Development prioritizes architectural clarity, reliability, and long-term maintainability over short-term workarounds.
- **Standard Library & Ecosystem Reuse**: Use established, maintained libraries and platform tooling across every layer (networking, serialization, UI components, concurrency, media playback, image decoding, collections) rather than writing custom wrappers or reimplementing standard functionality.

### 1.1 Repository Ownership & Provider SDK

The canonical provider SDK and testkit sources live in the separate `ineedmypills/ZenithAnimeSDK` repository. `Zenith.App`, `zenith-providers`, and `template/` consume Maven artifacts; the application must not contain copied SDK source modules. During development, CI checks out the SDK repository and publishes its artifacts to Maven Local before building.

The SDK Maven artifact and provider contract identifier are both `0.1.0` during pre-release development. These are internal, unpublished versions; breaking changes do not require a major version bump. The contract identifier is checked by the host before class loading.

For local development, publish the SDK before building this repository:

```bash
cd ../ZenithAnimeSDK
./gradlew publishToMavenLocal
cd ../Zenith.App
./gradlew check
```

The system is designed around strict Clean Architecture, unidirectional data flow (MVIKotlin), and hierarchical navigation (Decompose).

```mermaid
graph TD
    UI[Feature UI: Jetpack / Compose Multiplatform] --> Component[Decompose Component Context]
    Component --> Store[MVIKotlin Store]
    Store --> Domain[Core Domain: Pure Kotlin Entities & UseCases]
    Data[Core Data: Repositories, Ktor, Room KMP] --> Domain
    DI[Core DI: kotlin-inject] --> Component
    DI --> Store
    DI --> Data
```

### 1.2 Layer Hierarchy & Strict Boundaries

| Layer | Module | Dependencies | Permitted Contents | Forbidden Contents |
|---|---|---|---|---|
| **L0: Domain** | `:core:domain` | Pure Kotlin Standard Library | Entities, value objects, domain contracts (Repository interfaces), UseCases, typed error models (`arrow.core.Either`). | Android SDK, Compose, Ktor, SQLDelight, Room, Java standard library (`java.io.*`, `java.util.*`). |
| **L1: Data** | `:core:data` | `:core:domain`, Ktor, Room KMP, DataStore, Okio | Repository implementations, Ktor HTTP API clients, QuickJS runtime pool, Room KMP database drivers, caching logic. | UI, Compose, Decompose, Android Activity/View references. |
| **L2: Design System** | `:core:ui` | Compose Multiplatform, Haze, Material 3 Expressive | Canonical M3 design tokens, shared layout atoms, GLSL shaders, theme palettes (`MaterialKolor`), icons. | Repositories, Domain business logic, UseCases. |
| **L3: Features** | `:feature:*` | `:core:domain`, `:core:ui`, `:core:di` | Decompose components (`*Component`), MVIKotlin stores (`*Store`), Compose screens, MPV platform bindings (`libmpv` / `mpv-android` in `:feature:player`). | `:core:data`, cross-feature dependencies (`:feature:A` -> `:feature:B`). |
| **L3.5: Navigation** | `:navigation` | `:core:domain`, `:feature:*`, `:core:di` | Multiplatform Decompose navigation coordinators (`RootComponent`, `MainComponent`), top-level screen stack configs. | Direct feature-to-feature circular couplings, business logic. |
| **L4: Application Roots** | `:app`, `:desktopApp` | All modules | Platform entrypoints, root Compose host window, DI component graphs, agent control server. | Feature business logic, custom UI widgets. |

### 1.3 Pre-Release Zero Backwards-Compatibility Policy (Active during in-dev phase; to be removed post-1.0 release)
During pre-release/in-development phase, introducing or retaining code for "backwards compatibility" is strictly forbidden:
- **Zero Forwarding & Shims**: Never create delegation shims, bridge aliases, deprecated forwarding methods (e.g. `fun onBack() = onOutput(Output.NavigateBack)`), or temporary adapter wrappers on interfaces or classes.
- **Atomic End-to-End Delivery**: When an interface, contract, or model evolves, refactor all call-sites, UI screens, platform variants, and tests within the exact same atomic change.
- **Zero Deprecation Annotations**: `@Deprecated` is forbidden in production code. All breaking changes are immediate and clean.
- **Post-Release Repeal**: This rule is enforced strictly during internal active development and will be repealed after public 1.0 release when external consumer binary stability becomes required.

---

## 2. Unidirectional Data Flow (MVIKotlin)
All state management across feature modules is strictly unidirectional and stateless:
- **`Intent`**: User action or lifecycle event sent from Component to Store (`store.accept(intent)`).
- **`Action`**: Internal triggers emitted by Bootstrapper on lifecycle events or external Flow observations.
- **`Message`**: Pure state mutations dispatched exclusively by the Executor to the Reducer (`dispatch(message)`).
- **`State`**: Immutable UI representation utilizing `kotlinx.collections.immutable` (`PersistentList`, `ImmutableMap`).
- **`Label`**: One-off side effects (navigation requests, toast notifications, playback cues) published via `publish(label)`.

### 2.1 The Stateless Executor Rule
`CoroutineExecutor` instances must NEVER contain mutable `var` fields. All state mutations must flow through `dispatch(Message)` into the Reducer.

---

## 3. Decompose Component Model
Components in Zenith.App serve as lifecycle-aware controllers decoupling UI from business logic:
- **No Repositories in UI**: `@Composable` screens never touch repositories, managers, or use cases. They interact solely with `Component` interfaces and `State`.
- **Pure Component Interfaces**: Component interfaces expose only `Value<State>`, `Flow<Label>`, child slots/stacks (`Value<ChildSlot<...>>`, `Value<ChildStack<...>>`), and UI callback methods (`onIntent(...)`). Dedicated settings and host coordination components (`SettingsComponent`, `PlayerComponent`) may expose injected managers for direct preference observation.
- **Slot Navigation for Modals**: Persistent bottom sheets, filter drawers, download panels, and multi-step modal flows are governed by Decompose `ChildSlot` (`SlotNavigation<Config>`). Ephemeral, unstacked UI state (e.g. simple `AlertDialog` confirmations, context dropdown menus, localized input focus) is permitted to use canonical Compose `remember { mutableStateOf(...) }`, eliminating ceremonial boilerplate for trivial popups.
- **No Pass-Through UseCases**: Single-line UseCases that merely wrap a single repository call without business logic or transformation are prohibited; inject the repository directly into the Store/Component.

---

## 4. Provider Neutrality
The provider ecosystem is modular and user-configured:
- Zero hardcoded provider flags (`is<Provider>Active`) in domain, UI, or feature logic.
- Source ordering and resolution must strictly follow the user's preference chain registered in `ProviderRegistry` and `SettingsRepository`.

### 4.1 Unsigned Provider Package & Portable QuickJS Execution Model
`.zpk` packages intentionally remain unsigned so community authors can publish freely without publisher keys, certificate authorities, or manual fingerprint approval. A SHA-256 catalog checksum detects transfer corruption and content mismatches but does not authenticate the publisher.

The execution model runs pure TypeScript-to-JavaScript bundles executed in-process by QuickJS (`quickjs-kt`) via an isolated runtime pool (`DefaultQuickJsRuntimePool` in `:core:data`):
- **Universal Single-Binary Package (`zpk`)**: Packages contain `manifest.json`, `settings.json`, `icon.png`, and a single minified `index.js` entrypoint. Dual-binary compilation (JVM JAR + Android DEX) and external OS sandbox processes (`bubblewrap`, `isolatedProcess`) have been completely purged from the core.
- **In-Process Isolated `QuickJSRuntime` Pool**:
  - **Thread Confinement**: Dedicated single-threaded coroutine dispatcher (`appDispatchers.io.limitedParallelism(1)`) per runtime instance.
  - **Memory Ceiling**: Capped at **64 MiB** per runtime via `JS_SetMemoryLimit`, preventing runaway memory exhaustion during Cheerio DOM tree parsing and transparently recovering through typed `DomainError.ProviderOutOfMemory`.
  - **Preemptive Execution Deadlines**: `JS_SetInterruptHandler` and coroutine timeouts abort runaway loops, ReDoS backtracking, and hung scripts into typed `DomainError.ProviderExecutionTimeout`.
  - **Automatic Disposal**: Runtimes are automatically disposed after 30 seconds of inactivity and recreated transparently on demand.
- **In-Heap DOM Parsing**: In-bundle **Cheerio** (powered by `htmlparser2`) executes fully within the QuickJS heap, eliminating chatty cross-process IPC calls on DOM node traversal and providing standard jQuery-like `$('selector')` selectors via `@zenith/sdk/dom`.
- **Deobfuscation & Cryptography**: Native QuickJS `eval()` handles packed scripts (`eval(function(p,a,c,k,e,d)...)`) in sub-millisecond time. Standard pure-JS cryptographic modules (`crypto-js`, `unpacker`) are bundled directly for URL and token decryption without host round-trips.
- **Mediated Network Broker & Fetch API**: Scripts perform network operations strictly via `context.fetch()` (standard Fetch API compatible), mediated by Zenith's host Ktor HTTP broker. The broker enforces manifest redirect allowlists, cookie persistence, request/response body bounds (8 MiB), anti-bot challenge detection, and exponential backoff retry. Direct network and host application files are denied.
- **Native Material 3 Settings UI**: `settings.json` defines declarative M3 UI controls (`Toggle`, `MirrorList`, `Text`, `Action`) rendered natively by Compose without executing JavaScript. QuickJS accesses preferences on-demand via `context.getSetting(key)`.
- **Author Workflow & Tooling**: Community authors develop using the `zenith-provider-template` with TypeScript, `esbuild`, and Vitest for offline unit testing against mocked HTML fixtures. Single-command packaging `npm run package` produces a lightweight `.zpk` archive (~50–150 KiB).
- **Phased Migration**: Phase 1 (In-Process Pool), Phase 2 (Contracts & `@zenith/sdk`), Phase 3 (Template & Vitest Harness), and Phase 6 Core Purge (OS sandboxes and subprocess machinery) are complete. Pilot and catalog plugin ports are managed in external plugin repositories.

### 4.2 Invariants & Bounded Execution Guarantees
- Direct and catalog installation accept `.zpk` packages without requiring a signature; raw JAR/DEX installation is strictly rejected.
- The host accepts only an exact `PluginManifest.sdkVersion == ProviderSdkInfo.VERSION` match and rejects incompatible packages before execution.
- ZIP package limits (32 MiB total uncompressed, 5 MiB entrypoint, 256 KiB manifest/icon/settings, max 100 entries) remain strictly enforced. Package entry paths must stay at the archive root.
- During pre-release development, the SDK contract identifier is `0.1.0`; breaking contract changes are expected and execute as atomic end-to-end refactorings.
- Every provider implements suspend `dispose()` for owned resources. `DefaultProviderRegistry` invokes it after unregistering or replacing the provider; `BaseZenithProvider` clears its stored `ProviderContext` and then invokes `onDispose()`. Cleanup failures are logged without restoring removed providers, while coroutine cancellation propagates.
- Package building and verification live in `ZenithAnimeSDK` (`template/tools/` and `@zenith/sdk/package`) and produce the exact same envelope format expected by the Kotlin parser.
- Google Drive backups include installed `.zpk` archives, validate provider IDs and SHA-256 checksums before installation, and enforce a 128 MiB aggregate package limit. Exceeding the limit produces a visible sync error rather than silently omitting packages.
- Android Auto Backup and device-transfer rules exclude the provider executable directory; restoring provider code is explicit through the warned in-app Google Drive flow.

---

## 5. Make Illegal States Unrepresentable (Type-Driven Correctness)

### 5.1 Strongly Typed Domain Identifiers (`value class`)
Raw primitives (`Int`, `String`) for domain identifiers are banned in domain and navigation signatures:
- Use `@JvmInline value class AnimeId(val value: Int)`
- Use `@JvmInline value class EpisodeNumber(val value: Int)`
- Use `@JvmInline value class CharacterId(val value: Int)`
- Use `@JvmInline value class PersonId(val value: Int)`
- Use `@JvmInline value class MangaId(val value: Int)`
- Use `@JvmInline value class ProviderId(val value: String)`

This prevents accidental argument swapping at compile time with zero runtime allocation overhead.

### 5.2 Exhaustive Sealed UI Modeling (`LceState<T>`)
Multi-boolean "half-states" (`isLoading: Boolean`, `error: String?`, `data: T?`) are strictly banned.
All async UI content is modeled via sealed state hierarchies:
```kotlin
sealed interface LceState<out T> {
    data object Loading : LceState<Nothing>
    data class Content<out T>(val data: T) : LceState<T>
    data class Error(val error: DomainError) : LceState<Nothing>
}
```
Compose screens must handle states via exhaustive `when (state)` expressions enforced by the compiler.

---

## 6. Visibility Wall & Railway I/O Boundary

### 6.1 Data Layer Internal Visibility
All concrete implementations in `:core:data` (`*RepositoryImpl`, `*ParserImpl`, DAO implementations, Ktor services) must be declared `internal`.
Only domain interfaces and `@Component` DI providers may cross module boundaries into `:feature:*` or `:app`. This physically prevents feature layers from directly instantiating or coupling to concrete data implementations.

### 6.2 Railway-Oriented Error Handling
External I/O (HTTP requests, parsing, disk access) must never leak uncaught exceptions into the feature layer:
- Repositories return typed results: `arrow.core.Either<DomainError, T>` or `Flow<T>`.
- Exceptions must be caught at the network/data boundary and mapped into `DomainError` sealed types.

---

## 7. Decompose Component Output Contracts
Components must avoid scattered constructor lambdas. Cross-component communication must be structured using sealed `Output` interfaces:
```kotlin
sealed interface DetailsOutput {
    data class OpenPlayer(val animeId: AnimeId, val episode: EpisodeNumber) : DetailsOutput
    data class OpenCharacter(val characterId: CharacterId) : DetailsOutput
    data object NavigateBack : DetailsOutput
}
```
The parent component handles child navigation through a single exhaustive `onOutput: (DetailsOutput) -> Unit` callback.

---

## 8. Compose Stability & Stateless Executors
- **Zero Mutable Vars in Executors**: `CoroutineExecutor` instances must contain zero `var` fields. All state is held exclusively in the Store `State` and modified via Reducer `dispatch(Message)`.
- **Immutable State Collections**: All collections in Store `State` must use `kotlinx.collections.immutable` (`ImmutableList`, `PersistentList`, `ImmutableMap`). Unstable standard collections (`List`, `Map`, `Set`) are banned in UI state.
- **Stable Models**: Domain models passed to Compose UI should be marked with Compose `@Immutable` or `@Stable`.

---

## 9. Semantics-First UI Mandate
Every interactive UI component (buttons, search inputs, list items, toggles) must be declared with either:
- An explicit `Modifier.testTag("<meaningful_tag>")`, or
- Material semantics accessibility properties (`Role.Button`, `Role.Switch`, `contentDescription`).

Interactive elements must have semantics or test tags to support automated UI testing and the Zenith Control Protocol.

---

## 10. Automated Architectural Enforcement
Architectural and static checks are validated mechanically in CI and local pre-commit hooks via `./gradlew check` (`detektAll`, `buildHealth`, unit tests, and `spotlessApply`). If a rule cannot be checked automatically, it is considered unenforced and fragile.

---

## 11. Multiplatform Purity & Anti-Duplication Architecture (DRY Mandate)
Platform source sets (`androidMain`, `jvmMain`) must strictly contain only native OS bindings, platform window hosts, and system APIs that physically cannot be expressed in multiplatform Kotlin. All business logic, algorithms, stream/file processing, and UI atoms must reside in `commonMain`.

### 11.1 Single Source of Truth for Platform Identity
- Platform identity is modeled in `:core:domain` via a strongly typed model:
  ```kotlin
  enum class AppPlatform { Android, Desktop, AndroidTV }
  ```
- Fragmented, redundant `PlatformInfo` definitions across `:core:ui` and `:core:data` are prohibited. Platform identity is supplied via DI as `AppPlatform` or `PlatformInfoProvider` originating from the application root.

### 11.2 Pure Multiplatform I/O & Compression
- **Zero `java.util.zip.*` in Platform Code**: Compression and archive streaming must be 100% multiplatform in `commonMain` using `okio` (`okio.GzipSource`, `okio.GzipSink`, `okio.Buffer`).
- **No `expect/actual` for Utility Algorithms**: `GzipCompression` and `ZipArchiveWriter` are pure Kotlin classes in `:core:data/commonMain`. Platform duplication of identical `java.util.zip` logic between `androidMain` and `jvmMain` is strictly banned.

### 11.3 Unified Cover Color & Palette Extraction
- Image loading and palette calculation in `:core:ui` use Coil 3 multiplatform primitives (`coil3.PlatformContext`, `SingletonImageLoader`, `PaletteExtractor`) directly in `commonMain`.
- Separate `AndroidCoverColorCalculator` and `JvmCoverColorCalculator` implementations are consolidated into a single `DefaultCoverColorCalculator` in `commonMain`.

### 11.4 Unified Player Engine & Ambient Lighting
- **Core Engine Sharing**: `MpvZenithPlayer` in `:feature:player/commonMain` owns the player state machine, options construction, track selection, shader pipeline configuration, and ambient lighting orchestrator.
- **Ambient Lighting Deduplication**: The ambient sampling coroutine loop, frame extraction scheduling, edge-color pixel aggregation algorithm, and color smoothing live exclusively in `commonMain`. Platform subclasses (`AndroidZenithPlayer`, `DesktopZenithPlayer`) provide only the native frame capture bridge (`captureAmbientFrame()`).
- **Shader Pipeline Unification**: GLSL shader assets, parameter patching (`ShaderPatcher`), and shader library cataloging (`MpvShaderLibrary`) live in `commonMain`, eliminating redundant desktop and Android shader managers.

### 11.5 Adaptive UI & Shared Components
- **Mobile-First Baseline**: The mobile UI layout, typography scales, card proportions, visual rhythm, and animations serve as the baseline for all screens.
- **Single Source Composables**: Feature screens (`:feature:*`) must compose layouts from shared, atomic composables (`*Card`, `*Banner`, `*Grid`, `*Row`) defined in `commonMain` rooted in the mobile reference design.
- **Dynamic Fluid Adaptation**: Responsive layout adjustments across phone, foldable, tablet, desktop, and TV are driven adaptively via `WindowSizeClass` (Compact $\to$ Medium $\to$ Expanded), scaling columns, side navigation rails, and padding dynamically without duplicate screen files.
- **TV Focus Extensions**: Android TV shares 100% of the common composables, layering D-pad focus indicators (`Modifier.focusable()`, focus scale rings, remote key handlers) directly onto the shared atoms without parallel TV screen trees.

### 11.6 Unified Cross-Platform Navigation & Root Coordinator
- Decompose navigation is 100% cross-platform. Maintaining parallel root navigation trees across `:app` (`DefaultRootComponent`, `RootContent`) and `:desktopApp` (`DefaultDesktopRootComponent`, `DesktopRootContent`) is strictly prohibited.
- `RootComponent`, its `@Serializable Config` hierarchy, child stack management, deep-link routing, and `RootContent` layout reside in a shared navigation layer in `commonMain`. Platform roots (`app` and `desktopApp`) invoke the unified `RootContent(rootComponent)`. Desktop-specific features (command palette, shortcuts dialog, window toggles) are injected via unified action handlers.

### 11.7 Unified Multiplatform Dependency Injection (`kotlin-inject` KMP)
- `kotlin-inject` is multiplatform. Parallel maintenance of manual DI graphs on Desktop (e.g. `DesktopDI`, `DesktopDataDI`, `DesktopUseCasesDI`, `DesktopDatabaseDI` with manual `by lazy` properties) alongside Android `@Component` graphs is prohibited.
- The root dependency injection component lives in `commonMain` (`:core:di` / shared graph) and wires all repositories, use cases, stores, and components. Platform targets provide only platform-native primitives (`PlatformContext`, `MpvEngine`) to the root component.

### 11.8 Consolidated Notification Architecture
- Fragmenting notification delivery across multiple domain-specific managers (`DownloadNotificationManager`, `AnimeUpdateNotificationManager`, `ImportNotificationManager`) with empty platform stubs on Desktop is prohibited.
- Notification handling is unified into a single `AppNotificationManager` in `commonMain` with typed events (`showProgress`, `showAlert`, `showStatus`), backed by native notifications on Android and desktop notification integrations.

### 11.9 Generalized Multiplatform File Picker
- Domain-isolated file pickers (e.g. `rememberBookmarkFilePicker`) are prohibited.
- A general-purpose multiplatform `rememberFilePicker(mimeType, onFilePicked)` composable in `:core:ui` serves all file selection use cases (bookmark backup archives, `.zpk` provider packages, subtitles, and torrent files).

### 11.10 Consolidated Report Export Architecture
- Redundant platform implementations of `ReportExportRepository` (`AndroidReportExportRepositoryImpl`, `DesktopReportExportRepositoryImpl`) using `java.io.File` are prohibited.
- `PlatformContext` exposes `downloadsDir: okio.Path`. `DefaultReportExportRepositoryImpl` is a single class in `commonMain` utilizing Okio filesystem operations (`okio.FileSystem.SYSTEM`).

### 11.11 Pragmatic Compose UI State & Decompose Boundaries
- **Decompose for Screen Navigation**: Decompose `ChildStack` and `ChildSlot` manage full-screen transitions, multi-screen navigation flows, and persistent stateful panels (e.g. player controls overlay, main tabs).
- **Pragmatic Local State**: Simple, ephemeral UI state (context menu visibility, basic `AlertDialog` confirmations, localized input focus) is permitted to use canonical Compose `remember { mutableStateOf(...) }`, eliminating excessive boilerplate configurations for trivial popups.

### 11.12 Elimination of Pass-Through UseCase Shims
- 1-line `UseCase` classes that perform zero validation, caching, orchestration, or data transformation and merely forward calls directly to a `Repository` method (e.g. `GetPopularAnimeUseCase`, `GetMalIdUseCase`, `GetHomeDataUseCase`, `UpdateBookmarkUseCase`) are prohibited.
- MVI Stores, Decompose Components, and background coordinators MUST interact directly with the corresponding `Repository` interface (`AnimeRepository`, `BookmarkRepository`).

### 11.13 Restrictions on `expect/actual` for Business Dependencies
- Using `expect/actual` functions for business interfaces or platform-specific service implementations (e.g. `expect fun createDownloadNetworkObserver(...)`, `expect fun updateLauncherIcon(...)`) is strictly prohibited.
- System and business dependencies MUST be defined as clean domain/core interfaces and injected via the dependency injection graph (`kotlin-inject`), reserving `expect/actual` strictly for native platform types (`PlatformContext`).
- Trivial forwarding wrapper objects in platform code (e.g. `DesktopTrackParser`) are banned in favor of direct canonical multiplatform API calls (`MpvTrackParser`).

### 11.14 Bounded In-Memory Caching & Memory Leak Safeguards
- Repositories and managers must not maintain unbounded collections or `ConcurrentMap` instances across the lifetime of the application without capacity ceilings (LRU) or explicit cache invalidation mechanisms.
- All in-memory caches in `:core:data` must declare explicit size limits to ensure zero memory leaks in long-running desktop and mobile sessions.

# SNePS Kotlin Workbench — Migration Inventory

> Phase 1 inventory snapshot. Produced by reading the existing repository **without** modifying any `.kt` source. All paths are relative to the project root.

---

## 1. Project Root

- **Repository root:** the directory containing [`settings.gradle.kts`](../../settings.gradle.kts:1).
- **Build system:** Gradle (Kotlin DSL) with `gradle-wrapper.jar` present at [`gradle/wrapper/gradle-wrapper.jar`](../../gradle/wrapper/gradle-wrapper.jar:1).
- **Version catalog:** [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml:1).
- **Type-safe project accessors:** enabled in [`settings.gradle.kts`](../../settings.gradle.kts:1) via `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")`.

## 2. Gradle Modules

| Module | Build file | Purpose |
| --- | --- | --- |
| `:desktopApp` | [`desktopApp/build.gradle.kts`](../../desktopApp/build.gradle.kts:1) | Compose Desktop entry point ([`Main.kt`](../../desktopApp/src/desktopMain/kotlin/ru/mephi/schweppes/Main.kt:1)) |
| `:shared` | [`shared/build.gradle.kts`](../../shared/build.gradle.kts:1) | Composable root, navigation wiring, Koin init |
| `:domain` | [`domain/build.gradle.kts`](../../domain/build.gradle.kts:1) | Cross-cutting domain abstractions (project repository) |
| `:core:data` | [`core/data/build.gradle.kts`](../../core/data/build.gradle.kts:1) | Data layer (settings / repositories) |
| `:core:database` | [`core/database/build.gradle.kts`](../../core/database/build.gradle.kts:1) | Multiplatform settings storage |
| `:core:navigation` | [`core/navigation/build.gradle.kts`](../../core/navigation/build.gradle.kts:1) | `Config`, `BaseComponent`, Koin component factory |
| `:tool:sneps` | [`tool/sneps/build.gradle.kts`](../../tool/sneps/build.gradle.kts:1) | **SNePS backend** (Kotlin Multiplatform; only `kotlinx.serialization.json`) |
| `:feature:redactor` | [`feature/redactor/build.gradle.kts`](../../feature/redactor/build.gradle.kts:1) | Existing text/file redactor feature |
| `:feature:manual` | [`feature/manual/build.gradle.kts`](../../feature/manual/build.gradle.kts:1) | Existing manual screen |
| `:feature:settings` | [`feature/settings/build.gradle.kts`](../../feature/settings/build.gradle.kts:1) | Existing settings screen |

## 3. SNePS Backend Location

- **Module:** `:tool:sneps` rooted at [`tool/sneps/`](../../tool/sneps:1).
- **Source set:** Kotlin Multiplatform with `jvm("desktop")`. `commonMain` contains all current SNePS code.
- **Compose deps:** none — backend is pure Kotlin + `kotlinx.serialization`.
- **Tests:** `commonTest` (only 2 files, see §10).

## 4. UI Module / Navigation

- **Compose Desktop entry:** [`Main.kt`](../../desktopApp/src/desktopMain/kotlin/ru/mephi/schweppes/Main.kt:1) — uses Decompose `LifecycleRegistry`, `DefaultComponentContext`, and `RootComponent`; opens a single `Window { App(rootComponent) }`.
- **Shared App composable:** [`App.kt`](../../shared/src/commonMain/kotlin/ru/mephi/schweppes/App.kt:1).
- **Theme:** [`Theme.kt`](../../shared/src/commonMain/kotlin/ru/mephi/schweppes/theme/Theme.kt:1), [`Color.kt`](../../shared/src/commonMain/kotlin/ru/mephi/schweppes/theme/Color.kt:1), [`Type.kt`](../../shared/src/commonMain/kotlin/ru/mephi/schweppes/theme/Type.kt:1).
- **Navigation:**
  - [`RootComponent.kt`](../../shared/src/commonMain/kotlin/ru/mephi/schweppes/navigation/RootComponent.kt:1) — `StackNavigation<Config>` with `initialConfiguration = Config.Redactor`.
  - [`Child.kt`](../../shared/src/commonMain/kotlin/ru/mephi/schweppes/navigation/Child.kt:1) — three `Child` variants: `Redactor`, `Manual`, `Settings`.
  - [`Config.kt`](../../core/navigation/src/commonMain/kotlin/ru/mephi/schweppes/core/navigation/Config.kt:1) — sealed interface with three data objects + `navEntries` list.
- **Existing features:**
  - [`RedactorComponent.kt`](../../feature/redactor/src/commonMain/kotlin/ru/mephi/schweppes/feature/redactor/RedactorComponent.kt:1) / [`RedactorScreen.kt`](../../feature/redactor/src/commonMain/kotlin/ru/mephi/schweppes/feature/redactor/RedactorScreen.kt:1).
  - [`ManualComponent.kt`](../../feature/manual/src/commonMain/kotlin/ru/mephi/schweppes/feature/manual/ManualComponent.kt:1) / [`ManualScreen.kt`](../../feature/manual/src/commonMain/kotlin/ru/mephi/schweppes/feature/manual/ManualScreen.kt:1).
  - [`SettingsComponent.kt`](../../feature/settings/src/commonMain/kotlin/ru/mephi/schweppes/feature/settings/SettingsComponent.kt:1) / [`SettingsScreen.kt`](../../feature/settings/src/commonMain/kotlin/ru/mephi/schweppes/feature/settings/SettingsScreen.kt:1).
- **DI:** Koin 4.2.1, bootstrapped in [`KoinInit.kt`](../../shared/src/commonMain/kotlin/ru/mephi/schweppes/di/KoinInit.kt:1).

> ⚠️ **`:shared` does NOT depend on `:tool:sneps`.** No SNePS facade is injected into Koin and there is no `Config.SnepsWorkbench` entry. Wiring SNePS into navigation is part of Phase 10 of the implementation plan.

## 5. SNePS2 (Legacy Lisp) Sources

**Status:** not found locally.

Searched for the markers from §1 of the master prompt: `SNePS2-master`, `Sneps-2.7`, `snepslog`, `snip`, `snebr`, `SnepsGUI`, `JavaSnepsAPI`, `load-sneps.lisp`, `sneps_config.lisp`, `packages.lisp`, `system.lisp`, demo files (`*.demo`, `*.snepsul`, `*.snepslog`).

None are present in the working copy. Reference must be made against the upstream sources:

- https://github.com/SNePS/SNePS2
- https://cse.buffalo.edu/sneps/Downloads/

The compatibility matrix is therefore based on the Kotlin implementation versus the **published manuals/READMEs** of SNePS 2.7 and SNePSLOG; verification against an actual SNePS2 binary must be performed in a later iteration.

## 6. Demo Files

**Status:** not found locally. No `.demo`, `.snepsul`, `.snepslog` files exist in the workspace. Demo infrastructure ([`DemoReplayService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/DemoReplayService.kt:1), [`DemoCompatibilityCorpusRunner.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/DemoCompatibilityCorpusRunner.kt:1)) exists but currently has no corpus to consume.

## 7. Existing Documentation

None under `docs/`. This `docs/sneps/` directory is created in Phase 1.

## 8. Kotlin Class Inventory (`:tool:sneps`)

### 8.1 `domain/model` — serializable value objects

| File | Top-level types |
| --- | --- |
| [`Identifiers.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/Identifiers.kt:1) | inline value classes `NodeId`, `RelationName`, `ContextName`, `ConceptName`, `IndividualName`, `FrameName`, `FrameInstanceName`; `SnepsDefaults.DefaultContext` |
| [`Nodes.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/Nodes.kt:1) | enum `NodeKind { Base, Variable, Molecular, Pattern, Act }`, `SemanticNode`, `NetworkContext`, `RelationDefinition` |
| [`Terms.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/Terms.kt:1) | sealed `Term { Constant, Variable, Compound }`, `Atom`, `Substitution`, `Rule`, enum `RuleKind`, `AndOrConstraint` |
| [`Concepts.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/Concepts.kt:1) | `Intensional`, `Concept`, `Individual` |
| [`Frames.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/Frames.kt:1) | `FrameSlot`, `FrameType`, `FrameInstance` |
| [`Paths.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/Paths.kt:1) | sealed `SnepsPath` + `UnitPath`; full AST for path expressions |
| [`ActionModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/ActionModels.kt:1) | `PrimitiveActionResult`, `PlanDefinition`, `GoalPlanDefinition` |
| [`GraphModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/GraphModels.kt:1) | `KnowledgeGraph` (+ `toDot()`), `KnowledgeGraphNode`, `KnowledgeGraphEdge` |
| [`SnalpsModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/SnalpsModels.kt:1) | `GatnGrammar`, `GatnState`, `GatnArc`, `GatnParseNode`, `GatnParseResult`, `LexicalEntry`, `MorphologicalAnalysis` |
| [`SnebrModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/SnebrModels.kt:1) | `SupportSet`, `Contradiction`, `RestrictionSet`, `CulpritCandidate`, `BeliefRevisionDecision`, `BeliefRevisionAction`, `BeliefRevisionResult` |
| [`SnepsLogModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/SnepsLogModels.kt:1) | `SnepsLogMode` (1/2/3), sealed `SnepsLogCommand` (~14 variants), sealed `SnepsLogWff` (Atomic / Variable / Negated / Infix / Entailment / AndOr / Threshold / Universal / NumericalExists), `SnepsLogExecutionResult` |
| [`SnepsUlModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/SnepsUlModels.kt:1) | sealed `SnepsUlCommand` (~25 variants), `SnepsWireSpec`, `SnepsPathConstraint`, `SnepsAtomSpec`, sealed `SnepsUlExpression`, `DeduceLimit`, `DemoPauseMode`, `SnepsUlExecutionResult` |
| [`SnereModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/SnereModels.kt:1) | `SnereAct`, `SnerePlan`, `SnereGoalPlan`, `SnerePrecondition`, `SnereEffect`, `SnereExecutionTrace`, `SnereExecutionResult` |
| [`SnipModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/SnipModels.kt:1) | `SnipProcessId`, enum `SnipProcessState` (Ready / Waiting / Running / Reported / Suspended / Completed / Failed), `SnipRequest`, `SnipReport`, `SnipChannel`, `SnipProcess`, `SnipAgendaItem`, `SnipTraceEvent`, `SnipRunResult` |
| [`SnepsSnapshot.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/SnepsSnapshot.kt:1) | `SnepsSnapshot`, `ScriptExecutionResult`, `ScriptExecutionError` |
| [`CompatibilityModels.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/model/CompatibilityModels.kt:1) | `CompatibilityReport`, `DemoCompatibilityResult`, `FeatureCoverageItem`, etc. |

### 8.2 `domain/service`

| File | Type |
| --- | --- |
| [`Unifier.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/Unifier.kt:1) | object — Robinson unification with occurs check |
| [`PathEvaluator.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/PathEvaluator.kt:1) | full `SnepsPath` evaluator (Compose/Or/And/Not/KStar/KPlus/Restrict variants) |
| [`SnebrBeliefRevisionService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/SnebrBeliefRevisionService.kt:1) | basic SNeBR (contradiction detection + culprit candidates) |
| [`SnebrFullBeliefRevisionService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/SnebrFullBeliefRevisionService.kt:1) | extended SNeBR + `enum CulpritStrategy { HighestDegree, FirstHypothesis, Manual }` |
| [`SnipAgendaEngine.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/SnipAgendaEngine.kt:1) | basic agenda-driven SNIP |
| [`SnipAgendaChannelEngineV4.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/SnipAgendaChannelEngineV4.kt:1) | v4 — backward + forward, channels, processes |
| [`SnereExecutionEngine.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/SnereExecutionEngine.kt:1) | basic SNeRE (`achieve`, `perform`) |
| [`SnereFullExecutionCycle.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/SnereFullExecutionCycle.kt:1) | extended SNeRE with plans + built-ins |
| [`DirectedAcyclicOrder.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/domain/service/DirectedAcyclicOrder.kt:1) | DAG with cycle detection (concept/frame inheritance) |

### 8.3 `application/service`

| File | Role |
| --- | --- |
| [`SnepsEngine.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsEngine.kt:1) | **Central KB** (489 LOC): nodes / relations / contexts / facts / rules / concepts / individuals / frames / instances / plans / actions; fixed-point saturation (`materializeDerivedFacts`, up to 256 iters); registers built-in acts `say`, `believe`, `disbelieve`, `snsequence`, `do-all`, `do-one` |
| [`SnepsBackendService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsBackendService.kt:1) | interface + `DefaultSnepsBackendService` + `LmsKnowledgeBaseFactory` (LMS demo data) |
| [`SnepsUiFacadeV4.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsUiFacadeV4.kt:1) | UI-facing facade: `CommandLanguage { SNePSUL, SNePSLOG }`, journal, canvas graph, inspect, frame editor, `submitCommand`, `replayDemo` |
| [`FullSnepsUlParser.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/FullSnepsUlParser.kt:1) | full S-expression → `SnepsUlCommand` AST (≈25 commands) |
| [`FullSnepsUlRunner.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/FullSnepsUlRunner.kt:1) | executor for `SnepsUlCommand` (note: `InNet` returns placeholder) |
| [`SnepsLogParser.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsLogParser.kt:1) | lexer + WFF parser, infix ops, entailment, quantifiers |
| [`SnepsLogRunner.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsLogRunner.kt:1) | basic SNePSLOG runner |
| [`SnepsLogCompatibilityService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsLogCompatibilityService.kt:1) | compatibility runner that tracks wff names + frame definitions |
| [`SnepsScriptRunner.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsScriptRunner.kt:1) | simpler S-expression script runner used by tests/DSL |
| [`SExpression.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SExpression.kt:1) | internal `SExpression` sealed interface + `SExpressionParser` |
| [`GatnParser.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/GatnParser.kt:1) | GATN recursive-descent parser + default mini-grammar |
| [`SnalpsGatnCompatibilityService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnalpsGatnCompatibilityService.kt:1) | top-level GATN parse + surface |
| [`DemoCompatibilityCorpusRunner.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/DemoCompatibilityCorpusRunner.kt:1) | demo corpus runner producing `CompatibilityReport` |
| [`DemoReplayService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/DemoReplayService.kt:1) | step-by-step replay producing `DemoReplayDto` |
| [`FeatureCoverageCatalog.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/FeatureCoverageCatalog.kt:1) | hard-coded list of `FeatureCoverageItem` (10 entries) |
| [`SnepsCompatibilityBackendService.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsCompatibilityBackendService.kt:1) | interface + `DefaultSnepsCompatibilityBackendService` |

### 8.4 `application/mapper`, `dto`, `dsl`, `infrastructure/adapter`

| File | Role |
| --- | --- |
| [`SnepsDtoMapper.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/mapper/SnepsDtoMapper.kt:1) | `ScriptExecutionResult` → `ScriptRunResponse` |
| [`UiGraphMapper.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/mapper/UiGraphMapper.kt:1) | `KnowledgeGraph` → `CanvasGraphDto`, `SemanticNode` → `NodeInspectorDto` |
| [`UiDtos.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/dto/UiDtos.kt:1) | `CanvasGraphDto`, `CanvasNodeDto`, `CanvasEdgeDto`, `NodeInspectorDto`, `FrameEditorDto`, `FrameSlotEditorDto`, `InferenceJournalDto`, `InferenceJournalEventDto`, `DemoReplayDto`, `DemoReplayStepDto` |
| [`SnepsDtos.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/dto/SnepsDtos.kt:1) | request/response DTOs (ScriptRunRequest, ScriptRunResponse, etc.) |
| [`SnepsDsl.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/dsl/SnepsDsl.kt:1) | top-level `snepsKnowledgeBase { ... }` builder DSL |
| [`InMemorySnepsBackendAdapter.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/infrastructure/adapter/InMemorySnepsBackendAdapter.kt:1) | thin delegate over `DefaultSnepsBackendService` |
| [`SnepsNetSerializer.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/infrastructure/adapter/SnepsNetSerializer.kt:1) | JSON snapshot + `outnet` textual export |
| [`SnepsImportExportCompatibilityAdapter.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/infrastructure/adapter/SnepsImportExportCompatibilityAdapter.kt:1) | JSON / outnet / GraphML export |
| [`SnepsTool.kt`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/SnepsTool.kt:1) | top-level `SnepsTool` interface + `DefaultSnepsTool` |

## 9. Subsystems Present (with quality notes)

| Subsystem | Status | Quality notes |
| --- | --- | --- |
| **Core KB** | ✅ Present | `SnepsEngine` is large and central. Uniqueness principle and structural equality implemented. Saturation is **fixed-point** (256 iters), not the SNIP agenda/channel/process model. |
| **Path expressions** | ✅ Present | Full AST + evaluator (compose, or, and, not, kstar, kplus, restrict). `define-path` is supported. |
| **SNePSUL parser** | ⚠️ Two implementations | `FullSnepsUlParser` covers ~25 commands; `SnepsScriptRunner` runs a simpler subset directly from S-expressions. `InNet` is a placeholder returning a TODO string. |
| **SNePSLOG parser/runner** | ⚠️ Two implementations | Parser handles infix/`andor`/`thresh`/`all`/`nexists`. `SnepsLogRunner` + `SnepsLogCompatibilityService` overlap; modes 1/2/3 modelled but mode-specific behavior is not fully realised. |
| **SNIP** | ⚠️ Two implementations | `SnipAgendaEngine` (basic) and `SnipAgendaChannelEngineV4` (backward + forward). **Not wired into `SnepsEngine.deduce`**, which uses fixed-point closure. |
| **SNeBR** | ⚠️ Two implementations | `SnebrBeliefRevisionService` (basic) and `SnebrFullBeliefRevisionService` (with `CulpritStrategy`). Not integrated with `SnepsEngine.repairContradictions` flow end-to-end. |
| **SNeRE** | ⚠️ Two implementations | `SnereExecutionEngine` (basic achieve/perform) and `SnereFullExecutionCycle` (plans, preconditions, effects, built-ins). `SnepsEngine.attachBuiltInActions` registers say/believe/disbelieve/snsequence/do-all/do-one; `snif`, `sniterate`, `withsome`, `withall` are missing. |
| **SNaLPS / GATN** | ⚠️ Foundation only | `GatnParser` + default mini-grammar present. No lexicon loader, no semantic-action → SNePS node wiring beyond a trace list. |
| **Import / Export** | ⚠️ Partial | JSON snapshot, outnet textual, GraphML, DOT (via `KnowledgeGraph.toDot`) supported. `InNet` is a stub. No `.demo` file parser distinct from the SNePSUL parser. |
| **Concepts / Frames** | ✅ Present | `Concept` (with `Intensional`), `FrameType`, `FrameSlot`, `FrameInstance`. Slot validation against parent frames is implemented. |
| **Compatibility / Coverage reporting** | ✅ Skeleton | `FeatureCoverageCatalog` lists 10 features, `DemoCompatibilityCorpusRunner` produces categorised reports. |
| **DSL** | ✅ Present | `snepsKnowledgeBase { concepts; individuals; frames; rules; script(...) }`. |

## 10. Subsystems Missing or Stub-Only

| Area | Gap |
| --- | --- |
| **UI** | No SNePS Compose UI at all. Master prompt requires 14 components (see UI plan); none exist. |
| **Navigation** | No `Config.SnepsWorkbench`, no `Child.SnepsWorkbench`, no Koin bindings for SNePS in `:shared`. |
| **`:shared` ↔ `:tool:sneps` wiring** | `:shared/build.gradle.kts` does not depend on `:tool:sneps`. |
| **SNIP integration** | `SnipAgendaChannelEngineV4` exists but is not the engine used by `SnepsEngine.deduce`. |
| **SNeBR integration** | Contradiction repair in `SnepsEngine` is ad-hoc; restriction sets and culprit candidates are computed but not fed back through a unified workflow. |
| **SNeRE built-ins** | `snif`, `sniterate`, `withsome`, `withall`, `achieve` (via plans), `attach-primaction` registry are absent or partial. |
| **InNet / outnet round-trip** | `InNet` is a TODO; only export side is implemented. |
| **`.demo` file format** | No dedicated demo lexer that tolerates Lisp `;` comments + SNePS2-specific demo control commands distinct from SNePSUL. |
| **SNaLPS** | No lexicon loader; semantic actions do not assert SNePS nodes; no morphology beyond a stub. |
| **Tests** | Only 2 test files (see below). Master prompt §18 requires 10 test classes. |
| **Examples** | No `docs/examples/`. Master prompt §19 requires 6. |
| **Documentation** | None — master prompt §20 requires 11 documents (this file is one of them). |
| **Demo corpus** | No `.demo` files. |
| **Graph visualization** | No Compose Canvas renderer. |
| **Manual editing UI** | None. |

## 11. Existing Tests

| File | Tests | Notes |
| --- | --- | --- |
| [`SnepsEngineTest.kt`](../../tool/sneps/src/commonTest/kotlin/ru/mephi/schweppes/tool/sneps/SnepsEngineTest.kt:1) | 8 `@Test` methods | Uses `LmsKnowledgeBaseFactory`; covers ISA, frames, deduce, script runner, primitive action |
| [`SnepsCompatibilityV4Test.kt`](../../tool/sneps/src/commonTest/kotlin/ru/mephi/schweppes/tool/sneps/SnepsCompatibilityV4Test.kt:1) | 5 `@Test` methods | Parser, SNePSLOG askwh, SNIP backward, SNeBR contradiction, UI facade |

## 12. Checks Runnable in This Environment

### Can be performed statically (no runtime needed)

- Package-name consistency review.
- Import resolution review.
- `commonMain` ↔ `desktopMain` compliance (no `java.io.File`/Swing/AWT in `commonMain`).
- DTO ↔ UI independence review.
- Domain ↔ Compose independence review.
- Verifying that `@Serializable` annotations cover all DTO + snapshot types.
- Verifying that absolute paths are not embedded in code.

### Requires runtime (deferred — see [`docs/sneps/ENVIRONMENT_LIMITATIONS.md`](ENVIRONMENT_LIMITATIONS.md:1) in a later phase)

The presence of a working JDK, Kotlin compiler and Gradle wrapper has **not** been confirmed in the workspace. The following commands are *prepared* but were not executed:

```
./gradlew :tool:sneps:compileKotlinDesktop
./gradlew :tool:sneps:desktopTest
./gradlew check
./gradlew :desktopApp:run
```

Per the master prompt §0, runtime verification is **not a blocker** for Phase 1.

## 13. Key Observations Influencing the Plan

1. The backend is rich but **not wired into the UI** — wiring is the largest single delta.
2. Multiple parallel implementations of SNIP / SNeBR / SNeRE indicate an in-progress consolidation; the plan must pick canonical engines and route `SnepsEngine` through them.
3. `materializeDerivedFacts` (fixed-point) and `SnipAgendaChannelEngineV4` (agenda) must be reconciled — the agenda engine should become the authoritative inference path so that an inference journal can be populated.
4. `InNet` placeholder is the main `import` gap; a `legacy-restore` adapter is required for SNePS2 outnet → Kotlin round-trip.
5. No Compose dependencies in `:tool:sneps`. UI work must remain in `:shared` (or a new `:feature:sneps`) and rely on existing DTOs.
6. SNePS2 sources are not present; compatibility wording must remain conditional ("subject to verification on a machine with the legacy archive").

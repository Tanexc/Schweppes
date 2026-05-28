# SNePS2 ⇄ Kotlin Compatibility Matrix

> Snapshot of feature coverage of the existing Kotlin port against SNePS 2.7 / SNePSLOG, taken at the start of Phase 1.
>
> The legacy SNePS2 source archive was **not found** in the workspace (see [`MIGRATION_INVENTORY.md`](MIGRATION_INVENTORY.md:1) §5). Source references therefore point to the upstream repository at https://github.com/SNePS/SNePS2 and the published manuals at https://cse.buffalo.edu/sneps/Downloads/. Every row marked **subject to legacy verification** must be re-checked against the original Lisp implementation in a later iteration.
>
> Legend for **Kotlin status**:
> - ✅ implemented and reachable from the application facade
> - 🟡 partially implemented (notes describe the gap)
> - 🧪 implementation present but not wired through `SnepsEngine` / `SnepsUiFacadeV4`
> - ❌ missing / stub only

---

## 1. SNePSUL commands

| SNePS2 Feature | Source Reference | Kotlin Status | Backend Tests | UI Status | Notes |
| --- | --- | --- | --- | --- | --- |
| `resetnet` | SNePS2/sneps/* | ✅ via [`SnepsEngine.reset`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsEngine.kt:62) | indirect (Engine tests) | ❌ none | Available through `SnepsUlCommand.ResetNet` |
| `define` (relation) | manual §"Relations" | ✅ [`SnepsEngine.defineRelation`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsEngine.kt:102) | indirect | ❌ none | |
| `undefine` (relation) | manual §"Relations" | 🟡 model exists in `SnepsUlCommand`; engine does not erase relations safely | none | ❌ none | Must check incident node count |
| `build` | manual §"Building" | ✅ [`SnepsEngine.build`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsEngine.kt:154) | indirect | ❌ none | Implements uniqueness principle |
| `assert` | manual §"Assertion" | ✅ `assertNode` / `assertWires` | indirect | ❌ none | |
| `add` | manual §"Adding" | 🟡 mapped to `assertWires` | indirect | ❌ none | No separate path; equivalent semantics |
| `activate` / `activate!` | SNePSLOG manual | 🟡 supported via SNePSLOG only | none | ❌ none | Not in SNePSUL parser command list |
| `erase` | manual §"Erase" | ✅ [`SnepsEngine.erase`](../../tool/sneps/src/commonMain/kotlin/ru/mephi/schweppes/tool/sneps/application/service/SnepsEngine.kt:182) | none | ❌ none | |
| `find` | manual §"Find" | ✅ via `findMolecular` | none | ❌ none | |

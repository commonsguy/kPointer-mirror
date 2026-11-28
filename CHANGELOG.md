# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.5.0] - 2026-11-28

### Added

- `kpointer-kxs` gains `KpaPrimitiveSerializer`, a public `KSerializer<KpaPrimitive>` bridging a
  backing-neutral `KpaPrimitive` to a kotlinx JSON primitive via a plain `@Serializable(with = …)`
  reference. Delegates to `JsonPrimitive.serializer()`; preserves the integer/decimal distinction
  (an integral value encodes as `28`, not `28.0`) and decodes to a `JsonPrimitiveAdapter`. Like
  kotlinx's own `JsonPrimitive` serializer, it requires a `Json` format.

### Changed

- Updated `kotlinx-serialization-json` from `1.11.0` to `1.13.0`. This is an `api` dependency of
  `kpointer-kxs`, so consumers of that module now receive `1.13.0` transitively.
- Updated `kotlinx-collections-immutable` from `0.5.1` to `0.5.2` (an `api` dependency of
  `kpointer-adapter`).
- Built with Kotlin `2.4.21` (from `2.4.10`), raising the transitive `kotlin-stdlib` requirement to
  `2.4.21`. TestBalloon (`1.2.0`) and Poko (`0.23.2`) were bumped in lockstep.
- Kotlin `2.4.20`+ ABI validation now also dumps the Android target, so each published module gains
  an `api/android/` reference dump alongside its existing JVM and klib dumps. The JVM and klib dumps
  are unchanged.
- Migrated Detekt from `1.23.8` (`io.gitlab.arturbosch.detekt`) to `2.0.0-alpha.6` (`dev.detekt`),
  preserving the existing `detektAll` aggregate's analysis coverage and strictness exactly.
- `hostTest` and `hostCheck` are joined by a new `compileAllKotlin` aggregate: `hostTest` only
  compiles a source set some module's test task depends on, so a target with main code and no tests
  previously went uncompiled by `hostCheck`.
- `check` and `hostCheck` now share a single hoisted `projectCheckTasks` list instead of two
  hand-maintained compositions, and each submodule's own `check` now reaches the root `detektAll`.
  Root `check` is materially heavier as a result — it now also runs `checkAbi`, `detektAll`,
  `koverGateReport`, and every format check.
- `subprojects { ... }` in the root build script is now guarded against a subproject with no build
  file, avoiding a phantom `check` task on a source-less container project.
- `packageConformance` now refuses to overwrite an existing `site/docs/conformance/dist/` ZIP unless
  `-PforceConformancePackage` is passed, since every ZIP there is a permanently-retained release
  artifact.

### Fixed

- `KPointer.plus(String)` now raises a `KPointerException` subtype for every Relative JSON Pointer
  failure. Previously, a prefix or index adjustment too large for an `Int` threw a plain
  `IllegalArgumentException`, which `canonicalErrorCode()` could not map. A prefix beyond `Int` range
  now fails with `RelativeLevelsExceedDepth` (it necessarily exceeds any pointer's depth), and a
  `-N` adjustment beyond `Int` range with `RelativeNegativeIndex`.
- Index-adjustment arithmetic no longer overflows. `/a/2147483647` + `"0+1"` previously wrapped to
  `-2147483648` and failed as `RelativeNegativeIndex`; any adjustment whose result exceeds
  `Int.MAX_VALUE`, including a `+N` adjustment beyond `Int` range, now fails with
  `RelativeAdjustNonInteger`, since kPointer cannot represent that index. An index segment beyond
  `Int` range was already reported as `RelativeAdjustNonInteger` and still is.
- The KDoc for `KPointer.parent` and `KPointer.pop()` said they throw `UnsupportedOperationException`
  on the root pointer; they have always thrown `IllegalStateException`, and now document that.

### Removed

- Deleted the vestigial `buildSrc/` directory (untracked, source-less) and the dead
  `allprojects { ... }` workaround that reassigned ktfmt's `*Scripts` task source — the plugin's own
  source was already equivalent.

## [0.4.0] - 2026-07-21

### Changed

- **Replaced** kPointer's ad-hoc "dot notation" with the JavaScript access path (`jsPath`) — the
  static member-access subset of JavaScript used by tools like Vega-Lite's `encoding.*.field`
  accessors (dot, quoted-bracket, numeric-bracket, with backslash escaping). `fromJsPath`/`toJsPath`
  replace `fromDotNotation`/`toDotNotation` in `kpointer-core`, and `KPointer.from()`'s bare-string
  branch now dispatches to `fromJsPath` — so `from("foo[0]")` array-indexes instead of yielding the
  literal key `"foo[0]"`. The notation count stays at three (RFC 6901, URI fragment, jsPath); this
  is a clean replacement, not an addition, since kPointer has no published consumers yet.
  `ConformanceCapabilities.dotNotation` is renamed to `jsPath` to match. The `KP-1004` error code is
  reused (not retired) for jsPath's single collapsed "malformed" error, generalizing its old
  "dot-notation produced an empty segment" meaning. The conformance suite bumps to `0.2.0`
  accordingly — see [`conformance/CHANGELOG.md`](conformance/CHANGELOG.md).
- Upgraded to Kotlin 2.4.10 (and the matching `1.0.1-K2.4.0` TestBalloon release). The
  `abiValidation {}` DSL migrated from `abiValidation { enabled.set(true) }` to a bare
  `abiValidation()`, following the Kotlin 2.4.0 removal of the `enabled` property. Committed ABI
  dumps were unaffected by the bump.
- The root `detektAll` aggregate (used by `hostCheck`, not the per-module `detekt` task) now
  analyzes test source as well as main source, closing a gap where test code went unlinted.

### Fixed

- `hostTest` and `hostCheck` now use Gradle's lazy `TaskCollection.matching()` to find each
  submodule's per-target test/verification tasks, instead of eagerly checking task names against
  `subprojects.tasks.names`. The eager form could throw when a submodule lacked one of the checked
  tasks (e.g. a JVM-only module with no `checkKotlinAbi` task); `checkAbi`/`updateAbi` were hardened
  the same way.

## [0.3.0] - 2026-07-18

### Added

- The conformance suite is now a distributable, versioned artifact in its own right, tracked by a
  new `conformanceSuite` catalog entry (independent of the library's `kpointer` version) and its own
  [`conformance/CHANGELOG.md`](conformance/CHANGELOG.md). Every schema's `$id` now resolves at
  `https://kpointer.commonsware.com/conformance/...` (the suite tree is mirrored into the Zensical
  site via `copyConformanceToSite`/`checkConformanceSite`), and the whole suite — fixtures, schemas,
  `manifest.json`, and its `README.md` — is downloadable as a versioned, checksummed ZIP via
  `packageConformance`/`checksumConformancePackage`. A new commonTest asserts every fixture file's
  `version` matches `suiteVersion`. See the site's [Distribution](https://kpointer.commonsware.com/porting/distribution/)
  and [Conformance Changelog](https://kpointer.commonsware.com/porting/changelog/) pages.
- `kpointer-adapter` now drives its own tests from the portable `conformance/algorithm/*` fixtures
  (resolve and mutate) against its public adapter API, so a green 100% koverGate on
  `kpointer-adapter` is a proxy for "every adapter branch is exercised by a portable fixture."
  The mapping from `KpaAccessError` subtypes to canonical `errorCode` strings is now public
  `kpointer-adapter` API as `canonicalErrorCode()`. The `:kpointer-conformance` module's own
  syntax/relative conformance tests were retired at this point, already covered by
  `:kpointer-core`; the module itself remains and is now published as the conformance-suite runner
  for adapter authors.
- `kpointer-core` now drives its own tests from the portable `conformance/syntax/*` fixtures
  (parsing, relative-apply, relative-compute) against its public `KPointer` API, so a green 100%
  koverGate on `kpointer-core` is a proxy for "every core branch is exercised by a portable
  fixture." The mapping from `KPointerException` subtypes to canonical `errorCode` strings is now
  public `kpointer-core` API as `canonicalErrorCode()`, reused by the conformance runners.
- Typed error taxonomy for conformance: a sealed `KPointerException` family (parse/relative) in
  `kpointer-core` and a sealed `KpaAccessError` family (resolve/mutate) in `kpointer-adapter`, each
  subtype extending the standard-library exception it replaces so existing `catch` sites are
  unaffected. Conformance fixtures gain a normative `errorCode` field on every `error` expectation,
  and each runner maps the caught exception to its canonical kind and asserts it. `KpaList.get(pointer)`
  now returns `null` (absent) for an out-of-range index, matching `KpaStruct.get`; relative-pointer
  numeric overflow is left port-specific (the spec declares no maximum).
- `kpointer-adapter` gains `RebuildableKpaStruct` and `RebuildableKpaList` interfaces, each extending
  their read-only counterpart (`KpaStruct` / `KpaList`) with a `factory` property. The `mutate {}`
  DSL extension functions are now defined on these interfaces instead of the base read interfaces,
  so calling `.mutate {}` on a read-only adapter (e.g. a `KsoupElementAdapter`) is a compile error
  rather than a silent runtime mistake. `KpaElementFactory.withMap` and `withList` now declare
  `RebuildableKpaStruct` / `RebuildableKpaList` return types. Adapter families that support mutation
  (kpointer-kxs, kpointer-yamlkt) implement the `Rebuildable*` interfaces; the read-only ksoup
  family implements the plain read interfaces.
- New `kpointer-adapter` shared abstractions for adapter implementors:
  - `BackedKpaElement<B>` interface — extends `KpaElement` and exposes a typed `backing` property,
    giving adapters a single property to implement instead of duplicating backing-element storage.
    `requireBacking<B>(libraryName)` is a companion inline extension that unwraps any `KpaElement`
    to its backing value or throws with a descriptive message; adapter families can use it as the
    sole body of their `toXxxElement()` conversion extension.
  - `AbstractKpaList<E>` — abstract `KpaList` that accepts a `List<E>` and delegates `size`,
    `get`, and `toList` to it; subclasses supply only `wrapElement` and `factory`.
  - `AbstractKpaStructMap<E>` — abstract `KpaStruct` that accepts a `Map<String, E>` and delegates
    `get`, `contains`, `keys`, and `toMap` to it; subclasses supply only `wrapElement` and `factory`.
  - `StringKpaPrimitive` — abstract `KpaPrimitive` that fixes all type flags to the string case and
    routes all accessors through a single abstract `content` property; string-only leaf primitives
    collapse from ~40 lines to a two-property subclass.
- `kpointer-adapter` gains typed read-access extensions for `KpaStruct` and `KpaList`: `stringAt`, `booleanAt`,
  `longAt`, `doubleAt`, `primitiveAt`, `structAt`, and `listAt`. Each function accepts both a `KPointer` and a
  `String` path (parsed via `KPointer.from`), and returns the typed value or `null` if the path is absent or the
  value's shape does not match. These eliminate the casting boilerplate of `(element as? KpaPrimitive)?.stringOrNull`
  and `(element as? KpaStruct)`, and integrate seamlessly with string-path navigation.
- `kpointer-ksoup` gains an `=outerHtml` synthetic accessor (with a matching `outerHtmlAt` extension) that
  resolves to the element's serialized markup including its own tags, and a shape-stable `=children:NAME`
  accessor that resolves to a list of the child elements named `NAME` (or `null` when there are none),
  ignoring a like-named attribute and never collapsing a single match to a struct. Like the other synthetic
  accessors, neither is listed in `keys`/`toMap()`.
- `kpointer-ksoup` gains a reserved `=`-prefix path-segment syntax. A trailing `=ownText`, `=text`, `=wholeText`,
  `=wholeOwnText`, or `=html` segment resolves to a string primitive built from the like-named KSoup `Element`
  method (with matching `ownTextAt`/`textAt`/`wholeTextAt`/`wholeOwnTextAt`/`htmlAt` convenience extensions), and a
  `=child:NAME` segment forces resolution to a child element over a like-named attribute. The synthetic accessors
  are resolvable by navigation but are not listed in `keys`/`toMap()`.
- New `kpointer-ksoup` module: read-only adapter implementations exposing HTML and XML documents parsed by
  [KSoup](https://github.com/fleeksoft/ksoup) as `KpaStruct` trees addressable by JSON Pointer. Elements map to
  structs whose keys are attribute names (excluding KSoup-internal attributes) and distinct child tag names;
  attributes win on a name clash; a repeated child tag becomes a `KpaList`. Attribute values are string
  primitives. Text nodes and mutation are not supported in this release. Targets JVM, Android, iOS, Linux x64,
  and JS.

### Fixed

- An invalid RFC 6901 tilde escape (`~` not followed by `0` or `1`, including a trailing `~`) is now
  rejected with a new `PointerInvalidTildeEscape` exception (`KP-1005`) instead of being silently
  passed through unescaped.
- List-index segments in `kpointer-adapter` (`KpaList.get`, and mutation via `set`/`remove`) are now
  parsed per RFC 6902's `array-index` grammar: leading zeros (`"01"`), non-ASCII digits (e.g.
  Arabic-Indic), and a leading sign (`"+1"`) are rejected rather than silently accepted, matching the
  strictness already documented for relative-pointer segments.
- `KpaStruct.get` now resolves to absent (`null`) when a struct key is missing partway through a
  pointer, rather than throwing `ResolveThroughPrimitive` — consistent with an out-of-range
  intermediate list index, which already resolved to absent.

### Changed

- `KpaStruct` and `KpaList` no longer declare a `factory` property. The factory is now on the new
  `RebuildableKpaStruct` and `RebuildableKpaList` sub-interfaces (see Added). The internal mutation
  helpers (`applyToStruct`, `removeFromStruct`, `applyToList`, `removeFromList`) now accept the factory
  as an explicit parameter threaded from the root, so nested elements no longer need to be rebuildable.
- `RebuildableKpaStruct.mutate` and `RebuildableKpaList.mutate` now return the `Rebuildable*` type instead of
  the base read-only type, enabling method chaining for successive mutations without a cast.
- `kpointer-kxs`: `JsonObjectAdapter` and `JsonArrayAdapter` now implement `RebuildableKpaStruct` and
  `RebuildableKpaList` respectively. `JsonElementFactory.withMap` / `withList` return types narrowed
  accordingly.
- `kpointer-yamlkt`: `YamlMapAdapter` and `YamlListAdapter` now implement `RebuildableKpaStruct` and
  `RebuildableKpaList` respectively. `YamlElementFactory.withMap` / `withList` return types narrowed
  accordingly.
- `kpointer-ksoup`: `KsoupElementAdapter` and `KsoupElementListAdapter` now implement plain `KpaStruct`
  and `KpaList`. The dummy `SimpleElementFactory` reference has been removed; calling `.mutate {}` on
  a ksoup adapter is now a compile error.
- `kpointer-kxs` adapter classes (`JsonObjectAdapter`, `JsonArrayAdapter`) now extend `AbstractKpaStructMap`
  and `AbstractKpaList` respectively, removing duplicated delegation boilerplate. `toJsonElement()` is now
  a single-expression call to `requireBacking("kxs")`.
- `kpointer-yamlkt` adapter classes (`YamlListAdapter`) now extend `AbstractKpaList`, removing duplicated
  delegation boilerplate. `toYamlElement()` is now a single-expression call to `requireBacking("yamlkt")`.
  `YamlMapAdapter` retains a full implementation because `YamlMap` uses `YamlElement` keys, not `String`.
- `kpointer-ksoup` string-only primitives (`KsoupAttributeAdapter`, `KsoupTextAdapter`) now extend
  `StringKpaPrimitive`, collapsing each from ~40 lines to a two-property subclass. `KsoupElementListAdapter`
  now extends `AbstractKpaList`.

## [0.2.0] - 2026-06-15

### Added

- `KpaPrimitive` now exposes typed accessors (`isString`, `isBoolean`, `isNumber`, `isNull`, `stringOrNull`,
  `booleanOrNull`, `doubleOrNull`, `longOrNull`) and `renderedString()` for inspecting and unwrapping leaf values
  without depending on a concrete adapter type.
- New `kpointer-yamlkt` module: adapter implementations for [YamlKt](https://github.com/him188/yamlkt) `YamlMap`,
  `YamlList`, and `YamlPrimitive` values, enabling reading and mutation via JSON Pointer paths. Primitive typing
  follows the YAML 1.2 core schema; non-literal map keys are filtered from pointer addressing. Targets JVM, Android,
  iOS, Linux x64, and JS — wasmJs is not supported because YamlKt does not publish that target.

### Changed

- `YamlPrimitiveAdapter` now derives `isNumber`, `doubleOrNull`, and `longOrNull` from a single
  `numericLiteralContent` helper. The change is internal and preserves all observable semantics;
  it eliminates an unreachable safe-call branch so `:kpointer-yamlkt` clears the 100% coverage gate.

## [0.1.0] - 2026-06-14

### Added

Initial release, after migration from the original [cw-json](https://codeberg.org/commonsguy/cw-json) project.

[Unreleased]: https://codeberg.org/commonsguy/kPointer/compare/0.5.0...HEAD
[0.5.0]: https://codeberg.org/commonsguy/kPointer/releases/tag/0.5.0
[0.4.0]: https://codeberg.org/commonsguy/kPointer/releases/tag/0.4.0
[0.3.0]: https://codeberg.org/commonsguy/kPointer/releases/tag/0.3.0
[0.2.0]: https://codeberg.org/commonsguy/kPointer/releases/tag/0.2.0
[0.1.0]: https://codeberg.org/commonsguy/kPointer/releases/tag/0.1.0

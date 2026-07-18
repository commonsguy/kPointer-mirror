# Conformance Suite Changelog

This changelog tracks the **conformance suite** (`suiteVersion` in `manifest.json`) — fixture
additions/removals, case-count changes, `errorCode`/capability changes, and schema-shape changes.
It is versioned independently of the kPointer library; see the
[library changelog](https://kpointer.commonsware.com/releases/) for adapter/API history.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the suite adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 0.1.0 - 2026-07-18

Initial published version of the suite.

### Added

- Five fixture files across two categories:
  - `syntax/parsing.json` (29 cases) — RFC 6901 parsing, fragment, dot-notation, and auto-dispatch
    encodings, including non-ASCII BMP, astral (surrogate-pair), and combining-mark keys, and an
    NFC-vs-NFD pair pinning that the two normalization forms are distinct, never-normalized
    segment strings.
  - `syntax/relative-apply.json` (16 cases) — applying a relative pointer string to an absolute
    pointer.
  - `syntax/relative-compute.json` (8 cases) — computing the relative pointer string between two
    absolute pointers.
  - `algorithm/resolve.json` (24 cases) — resolving an absolute pointer against a typed document,
    including a non-ASCII/astral struct key and the minimum safe-integer `long` bound
    (`-9007199254740991`), complementing the existing maximum-bound case.
  - `algorithm/mutate.json` (18 cases) — applying `set`/`remove` mutations to a typed document.
- A generated, out-of-band `manifest.json` (format `1.0`) recording the suite version and, per
  fixture file, its own version and case count — guards against a runner silently loading fewer
  files than it should.
- A single optional capability, `dotNotation`, gating dot-notation parsing/output cases via the
  `requiresCapability` fixture field.
- An 18-entry canonical `errorCode` taxonomy (`KP-1001`–`KP-4005`) spanning the parse, relative,
  resolve, and mutate layers, each case's `error` expectation optionally naming the specific code a
  conforming implementation must raise.
- A machine-readable `error-codes.json` registry of that taxonomy (schema: `error-codes.schema.json`)
  — code, layer, normative status, and meaning per entry — so a porter can generate an error enum or
  validate fixtures against known codes without scraping documentation. A unit test pins it to
  exactly the set of `errorCode` values used across `syntax/*` and `algorithm/*`.
- A JSON Schema for the `kpointer` CLI's `--full-report` output, `full-report.schema.json`, so a
  tool in another language can validate its own report output — or interoperate with tooling built
  against the reference report shape — without scraping the CLI docs. A unit test in the `cli`
  module validates real `--full-report` output, including failure, skip, and manifest-mismatch
  cases, against this schema.
- A typed element system (`string`/`boolean`/`long`/`double`/`null`/`struct`/`list`) for
  algorithm-layer fixtures, so JSON's native ambiguities (integer vs. float, null vs. absent) do not
  leak into the conformance data itself.
- JSON Schemas for every fixture file and for the manifest envelope itself, each declaring a
  canonical `$id` under `https://kpointer.commonsware.com/conformance/`.
- A committed, canonical `full-report.example.json` at the suite root — a `kpointer conformance
  --full-report` run against the real suite, pinned as both schema-valid and matching freshly
  generated output by a `cli` unit test — giving a foreign runner a reference report to diff its
  own output against. The `kpointer validate-report <file>` CLI subcommand validates any such
  report against `full-report.schema.json` directly.
- `LICENSE-CC-BY-4.0.txt` at the suite root, carrying the full CC BY 4.0 legal text matching the
  attribution language in `conformance/README.md`.

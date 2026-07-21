# kPointer Conformance Suite

This directory contains language-agnostic conformance fixtures for JSON Pointer libraries that
aim to be compatible with kPointer. Each fixture file is a JSON array of test cases. A
conformance runner in any language can deserialize these fixtures and verify its own
implementation without reading any Kotlin source.

The kPointer reference implementation dogfoods these fixtures: the `kpointer-core` module drives
its own test suite from `syntax/parsing`, `syntax/relative-apply`, and `syntax/relative-compute`,
so a 100% coverage gate on `kpointer-core` doubles as evidence that these fixtures exercise every
core code path.

## Documentation

Full documentation for the conformance suite — including the fixture schemas, error-kind catalogue,
element type system, relative-pointer grammar, JavaScript access path rules, and guidance for
writing a runner — is at:

**[kpointer.commonsware.com/porting/](https://kpointer.commonsware.com/porting/)**

A versioned, downloadable ZIP of the whole suite (fixtures + schemas + `manifest.json` + this
README) is published at
[kpointer.commonsware.com/porting/distribution/](https://kpointer.commonsware.com/porting/distribution/),
alongside a suite-specific
[changelog](https://kpointer.commonsware.com/porting/changelog/).

## Directory layout

```
conformance/
  manifest.json          # Generated inventory of every fixture file below — do not hand-edit
  manifest.schema.json
  error-codes.json        # Machine-readable registry of every canonical KP-XXXX error code
  error-codes.schema.json
  full-report.schema.json # Schema for the kpointer CLI's `--full-report` JSON output
  syntax/
    parsing.json          # RFC 6901 parsing, fragment, JavaScript access path, auto-dispatch
    js-access-path.json   # Dedicated JavaScript access path corpus (dot, bracket, escaping)
    relative-apply.json   # Applying a relative pointer string to an absolute pointer
    relative-compute.json # Computing the relative pointer string between two absolute pointers
  algorithm/
    resolve.json          # Resolving an absolute pointer against a document
    mutate.json           # Applying set/remove mutations to a document
```

`manifest.json` is regenerated with `./gradlew generateConformanceManifest` and verified with
`checkConformanceManifest` (wired into `check`); never edit it by hand. See
[the manifest section](https://kpointer.commonsware.com/porting/#the-manifest) of the porting docs
for its format and purpose.

`error-codes.json` is hand-authored but pinned by a unit test asserting it exactly matches the set
of `errorCode` values actually used across `syntax/*` and `algorithm/*`, so it cannot silently drift
from the fixtures. See [the error codes page](https://kpointer.commonsware.com/porting/error-codes/)
for the human-readable version.

`full-report.schema.json` documents the JSON shape of `kpointer conformance --full-report`, so a
runner written in another language can validate its own report output — or interoperate with tooling
built against the reference report shape — without scraping [the CLI docs](https://kpointer.commonsware.com/cli/).
A unit test in the `cli` module validates real `--full-report` output against this schema on every
build.

## License

Everything in this directory (or ZIP archive) that makes up the kPointer conformance suite is licensed under
[the Creative Commons Attribution 4.0 International license](https://creativecommons.org/licenses/by/4.0/)
(CC BY 4.0) — separately from the Apache 2.0 license covering the rest of the kPointer repository.
You may copy, redistribute, and adapt these files, including for commercial purposes, provided you
give appropriate credit, e.g.:

> kPointer Conformance Suite by [CommonsWare](https://commonsware.com/), from
> <https://kpointer.commonsware.com/>, licensed under CC BY 4.0.

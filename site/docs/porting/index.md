# The Conformance Suite

kPointer ships a **language-agnostic conformance suite** in the `conformance/` directory of the
repository. Each fixture file is a JSON array of test cases. A conformance runner in *any* language
can deserialize these fixtures and check its own implementation without reading a line of Kotlin.

The reference implementation dogfoods the suite: `kpointer-core` drives its own tests from the
`syntax/*` fixtures and `kpointer-adapter` from the `algorithm/*` fixtures.

If you are [writing a workalike in another language](workalike.md), these fixtures are your
acceptance test. This page describes their structure; the workalike guide covers the Kotlin-specific
idioms you will need to map.

## Directory layout

```
conformance/
  syntax/
    parsing.json          # RFC 6901 parsing, fragment, dot-notation, auto-dispatch
    relative-apply.json   # Applying a relative pointer to an absolute pointer
    relative-compute.json # Computing the relative pointer between two absolute pointers
  algorithm/
    resolve.json          # Resolving an absolute pointer against a document
    mutate.json           # Applying set/remove mutations to a document
```

## Normative versus advisory

Some expectation fields are **normative** — every conforming implementation must satisfy them.
Others are **advisory** — they describe kPointer-specific behavior a port may omit if the concept
does not apply.

| Field | Where | Normative? |
|-------|-------|:---------:|
| `rfc6901` | `parsing`, `relative-apply` | ✅ |
| `fragment` | `parsing` | ✅ |
| `depth`, `isRoot` | `parsing` | ✅ |
| `dotNotation` | `parsing` | ⚠️ advisory (skip if unsupported; `null` = skip) |
| `key` / `index` | `relative-apply` | ✅ |
| `element` | `resolve` | ✅ |
| `document` | `mutate` | ✅ |
| `type: "error"` (+ `errorKind`) | all | ✅ (see below) |

## Error kinds

Every `{ "type": "error", … }` expectation may carry an `errorKind` — a language-neutral string
naming *why* the operation failed. `errorKind` is **normative output**: a conforming implementation
must fail with the named kind. *How* the failure materializes is unconstrained, such as a Kotlin exception
hierarchy, a Rust `Result`/`enum`, or a TypeScript tagged error. When `errorKind` is absent or `null`,
the fixture accepts any failure.

The kinds span the parse, relative, resolve, and mutate layers — for example
`pointer-missing-leading-slash`, `relative-levels-exceed-depth`, `resolve-through-primitive`,
`mutate-remove-absent`, `mutate-append-token-misused`. The
[`conformance/README.md`](https://codeberg.org/commonsguy/kpointer/src/branch/main/conformance/README.md#error-kinds)
lists the full table.

!!! note "Numeric overflow is deliberately unspecified"

    The relative-pointer draft declares no maximum for the levels-up prefix or the `+N`/`-N`
    adjustment, so overflow is **port-specific**: no `errorKind`, no fixture. A port may choose its
    own behavior for arbitrarily large numbers.

### Absent versus error

Missing items are treated more gently than are trying to do the impossible:

- A resolution that simply **does not find** a value returns **absent** (`null` / `undefined`) — this
  covers **both** a missing struct key **and** an out-of-range list index. Throwing for either is a
  conformance failure.
- Only a **structural fault** is an error: navigating *through* a primitive, or addressing a list
  with a non-integer segment.

## The element type system

Algorithm-layer fixtures represent document nodes as typed objects rather than raw JSON, because raw
JSON cannot distinguish `42` (integer) from `42.0` (float), nor null-vs-absent. Every element carries
a `"type"` discriminator: `string`, `boolean`, `long`, `double`, `null`, `struct`, or `list`. The
explicit `long`-vs-`double` split lets single-numeric-type languages (JavaScript, AssemblyScript)
preserve and test the semantic distinction.

Two elements match when their `type`s agree, primitive `value`s are equal, struct keys map pairwise
with no extras, and lists are equal in length and elementwise.

## Coverage matrix — the JSON Pointer landmines

A conformance suite is only as good as the edges it names. The table below audits the classic RFC
6901 landmines against the current fixtures, so that **a missing row is visibly a missing fixture**.
"✅ covered" cites the fixture `name`; "⚠️" and "❌" flag gaps worth closing.

| Landmine | Status | Fixture(s) |
|----------|:------:|-----------|
| `~0` → `~` decode | ✅ covered | `tilde-zero-escape`, `resolve-tilde-encoded-key` |
| `~1` → `/` decode | ✅ covered | `tilde-one-escape`, `resolve-tilde-encoded-key` |
| `~01` decode **ordering** (`~0`→`~`, then `1` ⇒ `~1`, **not** `/`) | ❌ missing | *(add a dedicated `~01` case)* |
| Empty-key `"/"` → `[""]` (one empty segment, **not** root) | ❌ missing | *(only `""` = root is tested)* |
| Trailing-slash key `"/foo/"` → `["foo", ""]` | ❌ missing | *(add a trailing-slash case)* |
| Numeric segment on a **list** (integer index) | ✅ covered | `resolve-list-element-from-list`, `resolve-list-element-from-struct` |
| Numeric-looking **key on a struct** (`/0` as an object key, not an index) | ⚠️ partial | *(no struct with a numeric key)* |
| Non-integer segment addressing a list → error | ✅ covered | `resolve-list-index-not-integer`, `error-mutate-list-index-not-integer` |
| `-` append on an **array** (valid) | ✅ covered | `append-list-element` |
| `-` misused (`-` for removal / intermediate) | ✅ covered | `error-mutate-append-token-misused` |
| `-` append on a **non-array** (struct) → error | ❌ missing | *(add a `-`-on-struct case)* |
| `#` (index/key query) on root → error | ✅ covered | `error-hash-at-root` |
| Percent-encoding in a fragment (basic) | ✅ covered | `percent-encoded-fragment` |
| Malformed percent-encoding in a fragment → error | ✅ covered | `error-fragment-malformed-percent-encoding` |
| **Deep** percent-encoding (multiple / across multiple segments) | ⚠️ partial | *(only a single basic case)* |

The four ❌ rows and two ⚠️ rows are open fixture work. They are called out here rather than hidden so
that adding a fixture is a visible, trackable change — and so that a workalike author knows exactly
which edges the suite does **not** yet defend, and should test independently.

## Writing a runner

A minimal runner, per fixture category:

1. Deserialize the fixture JSON into typed objects using the schemas in the
   [`conformance/README.md`](https://codeberg.org/commonsguy/kpointer/src/branch/main/conformance/README.md).
2. Build the input (parse the pointer string, build the document from the typed elements, …).
3. Execute the operation under test.
4. Compare against the `expect` field; report pass/fail using the fixture `name` as the test-case id.

The `name` field is a stable, kebab-case identifier suitable as a test name in any framework.

Next: [Writing a Workalike](workalike.md) covers the Kotlin idioms you will meet in the reference and
how to map them into your target language.

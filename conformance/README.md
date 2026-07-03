# kPointer Conformance Suite

This directory contains language-agnostic conformance fixtures for JSON Pointer libraries that
aim to be compatible with kPointer. Each fixture file is a JSON array of test cases. A
conformance runner in any language can deserialize these fixtures and verify its own
implementation without reading any Kotlin source.

The kPointer reference implementation dogfoods these fixtures: the `kpointer-core` module drives
its own test suite from `syntax/parsing`, `syntax/relative-apply`, and `syntax/relative-compute`,
so a 100% coverage gate on `kpointer-core` doubles as evidence that these fixtures exercise every
core code path.

## Directory layout

```
conformance/
  syntax/
    parsing.json          # RFC 6901 parsing, fragment, dot-notation, auto-dispatch
    relative-apply.json   # Applying a relative pointer string to an absolute pointer
    relative-compute.json # Computing the relative pointer string between two absolute pointers
  algorithm/
    resolve.json          # Resolving an absolute pointer against a document
    mutate.json           # Applying set/remove mutations to a document
```

---

## Normative vs. advisory expectations

Some expectation fields are **normative**: every conforming implementation must satisfy them.
Others are **advisory**: they describe kPointer-specific behaviour that an implementation may
omit if the concept does not apply to its environment.

| Field | Where | Normative? | Notes |
|---|---|---|---|
| `rfc6901` | `syntax/parsing`, `relative-apply` | ✅ | RFC 6901 canonical form |
| `fragment` | `syntax/parsing` | ✅ | RFC 6901 §6 URI fragment form |
| `depth` | `syntax/parsing` | ✅ | Number of path segments |
| `isRoot` | `syntax/parsing` | ✅ | `true` iff `depth == 0` |
| `dotNotation` | `syntax/parsing` | ⚠️ advisory | kPointer-specific notation; omit this check if not supported. `null` in the fixture means skip |
| `key` / `index` | `relative-apply` | ✅ | Key/index result of a `#` query |
| `element` | `algorithm/resolve` | ✅ | Expected resolved element |
| `document` | `algorithm/mutate` | ✅ | Expected document after all mutations |
| `type: "error"` | all | ✅ | Implementation must reject the input. The failure's `errorKind` (see [Error kinds](#error-kinds)) is normative output; how it materializes (exception hierarchy, `Result` enum, …) is per-port |

---

## Error kinds

Every `{ "type": "error", ... }` expectation may carry an `errorKind` — a language-neutral string
naming *why* the operation failed. `errorKind` is **normative output**: a conforming implementation
must fail with the named kind. How the kind materializes in a port is unconstrained (a Kotlin
exception hierarchy, a Rust `Result`/`enum`, a TypeScript tagged error, …). When `errorKind` is
absent (or `null`) the fixture accepts any failure.

| `errorKind` | Layer | Normative? | Meaning |
|---|---|---|---|
| `pointer-missing-leading-slash` | parse | ✅ | RFC 6901 string did not start with `/`. |
| `fragment-missing-hash` | parse | ✅ | Fragment string did not start with `#`. |
| `fragment-malformed-percent-encoding` | parse | ✅ | Truncated or invalid `%XX` in a fragment. |
| `dot-empty-segment` | parse | ⚠️ advisory | Dot-notation produced an empty segment. Skip if dot notation is unsupported. |
| `relative-malformed-syntax` | relative | ✅ | Relative pointer syntactically malformed (collapses empty, no-leading-digit, leading-zero, bad adjustment, trailing junk). |
| `relative-levels-exceed-depth` | relative | ✅ | Requested more levels up than the base depth. |
| `relative-adjust-on-root` | relative | ✅ | Index adjustment applied at the root. |
| `relative-adjust-non-integer` | relative | ✅ | Index adjustment on a non-integer segment. |
| `relative-negative-index` | relative | ✅ | Index adjustment produced a negative index. |
| `relative-hash-on-root` | relative | ✅ | `#` used when the resolved pointer is root. |
| `resolve-through-primitive` | resolve | ✅ | Navigated through a primitive intermediate value. |
| `resolve-list-index-not-integer` | resolve | ✅ | Non-integer segment addressing a list. |
| `mutate-root` | mutate | ✅ | Set or remove targeted the root pointer. |
| `mutate-remove-absent` | mutate | ✅ | Removed a struct key that is not present. |
| `mutate-through-non-container` | mutate | ✅ | Navigated into an absent or primitive intermediate. |
| `mutate-invalid-list-index` | mutate | ✅ | List index is non-integer or out of range. |
| `mutate-append-token-misused` | mutate | ✅ | `-` used at an intermediate position or for removal. |

**Excluded — numeric overflow.** draft-bhutton-relative-json-pointer-00 declares no maximum for the
levels-up prefix or the `+N`/`-N` adjustment, so overflow is port-specific: it has no `errorKind`
and no fixture. A port may choose its own behavior for arbitrarily large numbers.

**Absent vs. error (normative, and easy to get wrong).** A resolution that simply does not find a
value returns **absent** (`null`/`undefined`), *not* an error. This covers **both** a missing struct
key **and** an out-of-range list index. Only a *structural* fault is an error: navigating *through* a
primitive, or addressing a list with a non-integer segment. A port using `map.get()` / `vec.get()`
(which return an optional) gets the out-of-range-is-absent behavior for free — that is the required
behavior; the inverse mistake (throwing for a missing key or index) is a conformance failure.

## Element type system (`SimpleDocElement`)

Algorithm-layer fixtures represent document nodes as typed objects rather than raw JSON values.
This avoids the integer/float ambiguity in JSON (where `42` and `42.0` are
indistinguishable) and the lack of a null-vs-absent distinction.

Every element object has a `"type"` discriminator:

| `type` | Additional fields | Description |
|---|---|---|
| `"string"` | `"value": <string>` | A UTF-8 string value |
| `"boolean"` | `"value": <boolean>` | A boolean value |
| `"long"` | `"value": <integer>` | A 64-bit signed integer |
| `"double"` | `"value": <number>` | A 64-bit IEEE 754 floating-point value |
| `"null"` | _(none)_ | An explicit null value |
| `"struct"` | `"fields": { <key>: <element> }` | An object / map of named elements |
| `"list"` | `"elements": [ <element>, … ]` | An ordered list of elements |

**Why explicit `"long"` vs. `"double"`?** Languages with a single numeric type (e.g. JavaScript
`number`, AssemblyScript `f64`) cannot distinguish these from a raw JSON number. The explicit
tag lets a conformant port preserve the semantic distinction and test round-trip fidelity
correctly.

**Structural equality for `element` and `document` expectations** — two elements match when:
- Their `type` fields are the same.
- For primitives: their `value` fields are equal.
- For `struct`: each key maps to a matching element, and there are no extra keys on either side.
- For `list`: lengths are equal and each element at the same index matches.

---

## Fixture schemas

### `syntax/parsing.json`

Tests that a pointer string is parsed (or rejected) correctly.

```jsonc
{
  "name": "unique-kebab-case-id",         // required
  "description": "Human-readable note.",  // optional
  "input": "<pointer string>",            // required
  "encoding": "<encoding>",               // required; see Encodings below
  "expect": { … }                         // required; see Expectations below
}
```

**`encoding` values**

| Value | Meaning |
|---|---|
| `"rfc6901"` | Strict RFC 6901: empty string or a string starting with `/` |
| `"fragment"` | RFC 6901 §6 URI fragment: must start with `#`; path portion is percent-decoded |
| `"dotNotation"` | Dot-notation: segments separated by `.`; bare `.` (or all dots) is root |
| `"auto"` | Auto-dispatch: `"/"` prefix → RFC 6901; `"#"` prefix → fragment; anything else → dot-notation |

**`expect` shapes**

```jsonc
// Parsing succeeded
{ "type": "success",
  "rfc6901": "",           // normative — canonical RFC 6901 string
  "fragment": "#",         // normative — URI fragment string
  "dotNotation": ".",      // advisory — omit check if not supported; null = skip
  "depth": 0,              // normative — number of segments
  "isRoot": true }         // normative — equivalent to depth == 0

// Parsing must fail
{ "type": "error" }
```

---

### `syntax/relative-apply.json`

Tests that a relative pointer string, applied to an absolute base pointer, produces the
correct result.

```jsonc
{
  "name": "unique-kebab-case-id",
  "description": "Human-readable note.",
  "base": "/a/b",          // required — absolute pointer in RFC 6901 form
  "relative": "1/c",       // required — relative pointer string (see grammar below)
  "expect": { … }          // required; see Expectations below
}
```

**`expect` shapes**

```jsonc
// Navigated to an absolute pointer
{ "type": "pointer", "rfc6901": "/a/c" }  // normative

// '#' query — resolved segment is a non-negative integer
{ "type": "index", "index": 2 }           // normative

// '#' query — resolved segment is a string
{ "type": "key", "key": "b" }             // normative

// Application must fail
{ "type": "error" }
```

---

### `syntax/relative-compute.json`

Tests that the relative pointer string *from* one absolute pointer *to* another is computed
correctly.

```jsonc
{
  "name": "unique-kebab-case-id",
  "description": "Human-readable note.",
  "from": "/a/b",                    // required — starting absolute pointer in RFC 6901 form
  "to": "/a/c",                      // required — target absolute pointer in RFC 6901 form
  "expectedRelative": "1/c"          // required — normative
}
```

The `expectedRelative` value is the *minimal* "go-up-N, then descend" form. Index adjustments
(`+N`/`-N`) are never used in computed results; the result never ends with `#`.

---

### `algorithm/resolve.json`

Tests that an absolute pointer resolves correctly against a document.

```jsonc
{
  "name": "unique-kebab-case-id",
  "description": "Human-readable note.",
  "document": { … },    // required — root SimpleDocElement (must be "struct" or "list")
  "pointer": "/foo",    // required — absolute pointer in RFC 6901 form
  "expect": { … }       // required; see Expectations below
}
```

**`expect` shapes**

```jsonc
// Pointer resolved to an element
{ "type": "element", "element": { … } }  // normative — SimpleDocElement

// Pointer targeted a key that does not exist
{ "type": "absent" }                      // normative

// Resolution must fail (e.g. navigating through a primitive)
{ "type": "error" }
```

The distinction between `absent` and `error` is normative — see [Error kinds](#error-kinds) for
the full rule. In short: a missing struct key **and** an out-of-range list index both return
"absent" (null/undefined in the host language), while navigating *through* a non-navigable value,
or addressing a list with a non-integer segment, is an error.

---

### `algorithm/mutate.json`

Tests that a sequence of mutations is applied correctly to a document.

```jsonc
{
  "name": "unique-kebab-case-id",
  "description": "Human-readable note.",
  "document": { … },         // required — root SimpleDocElement (must be "struct" or "list")
  "mutations": [ … ],        // required — ordered list of mutation objects
  "expect": { … }            // required; see Expectations below
}
```

**Mutation objects**

```jsonc
// Set (create or replace) a value
{ "type": "set", "pointer": "/x", "value": { … } }   // value is a SimpleDocElement

// Remove a key or list element
{ "type": "remove", "pointer": "/x" }
```

Mutations are applied in order. Each mutation operates on the document produced by the
previous one.

**`expect` shapes**

```jsonc
// All mutations succeeded; this is the final document
{ "type": "document", "document": { … } }  // normative — SimpleDocElement

// One or more mutations must fail
{ "type": "error" }
```

---

## Relative pointer grammar

The relative pointer string format follows
[draft-bhutton-relative-json-pointer-00](https://www.ietf.org/archive/id/draft-bhutton-relative-json-pointer-00.txt).
The grammar used by kPointer:

```
relative-pointer = non-negative-integer
                   [ index-adjustment ]
                   ( "" / "#" / "/" json-pointer-path )

non-negative-integer = "0"
                     / ( DIGIT1 *DIGIT )   ; no leading zeros

index-adjustment    = ( "+" / "-" ) non-negative-integer  ; no leading zeros in the number

json-pointer-path   = *( "/" reference-token )            ; RFC 6901 §3
```

Rules:
- A non-negative integer with leading zeros (e.g. `"01"`) is **rejected**.
- `#` terminates the string; no characters are allowed after it.
- An index adjustment (`+N` or `-N`) modifies the last segment of the pointer after ascending,
  treating it as an array index. It is an error if that segment is not a non-negative integer
  string, or if the adjusted value is negative.
- `#` after an index adjustment (`"0+1#"`) is valid.
- The suffix after `/` is parsed as a standard RFC 6901 pointer path (tilde-escaping applies).

---

## Dot-notation rules (advisory)

Dot notation is a kPointer extension not defined in any RFC. Implementations that do not
support it should skip `dotNotation` expectation fields in `syntax/parsing` fixtures.

- `.` (bare dot, or any all-dots string) → root pointer.
- `"foo"` → one segment `["foo"]`.
- `"foo.bar"` → two segments `["foo", "bar"]`.
- A leading `.` is stripped: `".foo"` → `["foo"]` (same as `"foo"`).
- Empty segments (trailing dot `"foo."`, consecutive dots `"foo..bar"`) are **rejected**.
- Segments may not contain a literal `.` character (no escape mechanism exists).

---

## Implementing a runner

A minimal runner in any language follows this pattern for each fixture category:

1. Deserialize the fixture JSON into typed objects using the schemas above.
2. Build the input (parse the pointer string, build the document from `SimpleDocElement`, etc.).
3. Execute the operation under test.
4. Compare the result against the `expect` field; report pass/fail and the fixture `name`.

The `name` field in each fixture is a stable identifier suitable for test-case names in any
test framework.

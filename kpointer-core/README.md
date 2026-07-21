# KPointer

An implementation of [RFC 6901](https://www.rfc-editor.org/rfc/rfc6901) JSON Pointer for Kotlin Multiplatform.
Provides parsing, segment access, and pointer arithmetic.

If you want to navigate or mutate JSON content using pointer paths, see the
[kpointer-adapter](../kpointer-adapter/README.md) module (for custom object tree representations) or the
[kpointer-kxs](../kpointer-kxs/README.md) module (for `kotlinx.serialization`).

## Supported Platforms

- JVM
- Android (minSdk 24)
- iOS (x64, arm64, simulatorArm64)
- Linux x64
- JavaScript
- WebAssembly (wasmJs)

## Dependency Setup

This library is published on [Maven Central](https://central.sonatype.com/artifact/com.commonsware.kpointer/kpointer-core).

### Direct Dependency

```kotlin
dependencies {
    implementation("com.commonsware.kpointer:kpointer-core:0.2.0")
}
```

### TOML

```toml
[versions]
kpointer = "0.2.0"

[libraries]
kpointer-core = { module = "com.commonsware.kpointer:kpointer-core", version.ref = "kpointer" }
```

```kotlin
dependencies {
    implementation(libs.kpointer.core)
}
```

## Usage

This API was inspired by [`kjson-pointer-core`](https://github.com/pwall567/kjson-pointer-core). The CommonsWare
edition has a slimmer API surface at the moment, but it supports more platforms than just the JVM.

`KPointer` objects are immutable, created by a factory function or by operations performed on existing `KPointer`
instances.

### Creating a Pointer

```kotlin
// Encoding-specific factories
val a = KPointer.fromKPointer("/foo/bar")      // strict RFC 6901
val b = KPointer.fromFragment("#/foo/bar")     // RFC 6901 §6 URI fragment
val c = KPointer.fromJsPath("foo.bar")         // JavaScript access path

// Convenience: from() dispatches by prefix
//   "/..." -> fromKPointer
//   "#..." -> fromFragment
//   otherwise -> fromJsPath (including the empty string)
val pointer = KPointer.from("/foo/bar")        // equivalent to fromKPointer

// The root pointer (represents the whole document)
val root = KPointer.ROOT
println(root.isRoot) // true
```

### Accessing Segments

```kotlin
val pointer = KPointer.from("/foo/bar/baz")

println(pointer.depth)  // 3
println(pointer[0])     // "foo"
println(pointer[1])     // "bar"
println(pointer[2])     // "baz"
```

### Navigation

```kotlin
val pointer = KPointer.from("/foo/bar/baz")

// Pop the first segment, returning (segment, remainder)
val (segment, remainder) = pointer.pop()
println(segment)    // "foo"
println(remainder)  // "/bar/baz"

// Parent pointer (all segments except the last)
println(pointer.parent) // "/foo/bar"

// Concatenate two pointers
val a = KPointer.from("/foo")
val b = KPointer.from("/bar")
println(a + b) // "/foo/bar"
```

### RFC 6901 Escaping

```kotlin
// ~1 decodes to /
val pointer1 = KPointer.from("/a~1b")
println(pointer1[0]) // "a/b"

// ~0 decodes to ~
val pointer2 = KPointer.from("/m~0n")
println(pointer2[0]) // "m~n"

// toString() re-encodes correctly
println(pointer1.toString()) // "/a~1b"
println(pointer2.toString()) // "/m~0n"
```

### URI Fragment Identifiers

RFC 6901 §6 defines how a JSON Pointer can be represented as a URI fragment identifier.
Use `fromFragment()` to parse a fragment and `toFragment()` to produce one:

```kotlin
// Parse from a URI fragment (must start with '#')
val pointer = KPointer.fromFragment("#/foo/bar")
println(pointer.toString()) // "/foo/bar"

// Convert to a URI fragment
val fragment = KPointer.from("/foo/bar").toFragment()
println(fragment) // "#/foo/bar"

// Characters that are not safe in URI fragments are percent-encoded
val encoded = KPointer.from("/c%d").toFragment()
println(encoded) // "#/c%25d"

// Round-trip
val original = KPointer.from("/g|h")
val rt = KPointer.fromFragment(original.toFragment())
println(rt == original) // true
```

### JavaScript Access Path

In addition to RFC 6901 syntax, a `KPointer` can be created from and emitted as a JavaScript access
path — the static member-access subset of JavaScript used by tools like Vega-Lite's
`encoding.*.field` accessors: dot-separated segments, `['…']`/`["…"]` quoted-bracket segments,
`[N]` numeric-bracket segments, and backslash escaping (`\.`, `\[`, `\]`) for a literal `.`, `[`, or
`]` inside a dot segment. A bracket is structural: a numeric bracket segment array-indexes, and a
quoted-bracket segment can hold any literal string, including one containing `.`.

```kotlin
// Parse a JavaScript access path
val pointer = KPointer.fromJsPath("foo.bar.baz")
println(pointer)            // "/foo/bar/baz"

// Brackets are structural, not literal
println(KPointer.fromJsPath("foo[0].bar"))        // "/foo/0/bar"
println(KPointer.fromJsPath("foo['a.b']"))        // one segment "a.b" under "foo"

// Emit a pointer as a JavaScript access path
val jsPath = KPointer.fromKPointer("/users/0/name").toJsPath()
println(jsPath)              // "users[0].name"

// Empty input yields the root pointer; the root pointer emits as ""
println(KPointer.fromJsPath("").isRoot)   // true
println(KPointer.ROOT.toJsPath())         // ""
```

`toJsPath()` is dot-preferred and lossless — it never throws: a numeric segment is emitted in
bracket form (`[0]`); a segment safe to write as a bare dot identifier (non-empty, containing none
of `.`, `[`, `]`, `'`, `"`, or `\`) is emitted as `.key`; any other segment is bracket-quoted
(`['…']`), with `'` and `\` backslash-escaped. `fromJsPath(pointer.toJsPath()) == pointer` holds for
every pointer, including `KPointer.ROOT`. A leading `.` is rejected (an empty first segment), and
`foo.`, `foo..bar` are rejected the same way — but a leading bracket is allowed, since it is needed
for round-tripping a pointer whose first segment is numeric or otherwise bracket-quoted.

### Relative JSON Pointers

[Draft RFC draft-bhutton-relative-json-pointer-00](https://datatracker.ietf.org/doc/html/draft-bhutton-relative-json-pointer-00)
defines Relative JSON Pointers — strings that navigate relative to a known base pointer.

Use `+` to apply a relative pointer to an existing `KPointer`. The result is a
`RelativePointerResult`, which is either a new `Pointer`, an array `Index`, or an object `Key`:

```kotlin
val base = KPointer.from("/foo/1")

// Navigate relative to the base pointer
when (val result = base + "1/0") {
    is RelativePointerResult.Pointer -> println(result.pointer)  // "/foo/0"
    is RelativePointerResult.Index   -> println(result.index)
    is RelativePointerResult.Key     -> println(result.key)
}

// Reach the root
println((base + "2") as RelativePointerResult.Pointer)  // Pointer("")

// '#' suffix: return the array index or object key of the current location
val idx = base + "0#"   // RelativePointerResult.Index(1)  — "1" is an integer segment
val key = base + "1#"   // RelativePointerResult.Key("foo") — "foo" is a string segment
```

Use `-` to compute the relative pointer that navigates from one `KPointer` to another.
The returned string always uses the "go-up-then-down" form (no index adjustments):

```kotlin
val a = KPointer.from("/foo/bar")
val b = KPointer.from("/foo/baz")
val rel = a - b           // "1/baz"
val roundtrip = a + rel   // RelativePointerResult.Pointer("/foo/baz") == Pointer(b)
```

Attempting to parse a Relative JSON Pointer with `KPointer.fromKPointer()` or `fromFragment()` throws
`IllegalArgumentException`. The convenience `from()` dispatcher routes such strings to `fromJsPath()` instead.

## Changelog

See [CHANGELOG.md](../CHANGELOG.md) for release history.

## License

Licensed under the [Apache License, Version 2.0](../LICENSE).

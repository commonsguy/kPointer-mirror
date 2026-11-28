# kPointer for YamlKt

Provides adapter implementations for [YamlKt](https://github.com/him188/yamlkt) `YamlMap` and
`YamlList` values, enabling reading and mutation via JSON Pointer paths. Built on top of
[kpointer-adapter](../kpointer-adapter/README.md) — all mutation operations produce a new immutable
value; the original is unchanged.

## Supported Platforms

- JVM
- Android (minSdk 24)
- iOS (x64, arm64, simulatorArm64)
- Linux x64
- JavaScript

> YamlKt 0.13.0 does not publish a `wasmJs` artifact, so this module does **not** target wasmJs.
> The other kPointer modules retain their wasmJs support.

## Dependency Setup

This library is published on
[Maven Central](https://central.sonatype.com/artifact/com.commonsware.kpointer/kpointer-yamlkt).

> `kpointer-yamlkt` exposes `kpointer-adapter`, `kpointer-core`, and the YamlKt library as
> transitive `api` dependencies. Declaring `kpointer-yamlkt` is sufficient — you do not need to
> add them separately.

### Direct Dependency

```kotlin
dependencies {
    implementation("com.commonsware.kpointer:kpointer-yamlkt:0.5.0")
}
```

### TOML

```toml
[versions]
kpointer = "0.5.0"

[libraries]
kpointer-yamlkt = { module = "com.commonsware.kpointer:kpointer-yamlkt", version.ref = "kpointer" }
```

```kotlin
dependencies {
    implementation(libs.kpointer.yamlkt)
}
```

## Usage

Most consumers should use the convenience extensions on `YamlMap`, `YamlList`, and `YamlElement`
directly. These let you read and mutate YamlKt values via JSON Pointer paths without going through
the adapter layer.

### Reading a Value

Use `elementAt` with a `KPointer` or a pointer string to retrieve a value:

```kotlin
val doc: YamlMap = Yaml.decodeYamlMapFromString(
    """
    user:
      name: Alice
      age: 30
    """.trimIndent()
)

val name: YamlElement? = doc.elementAt(KPointer.from("/user/name"))
println(name)  // Alice

// Pass a string directly — KPointer.from is called for you
val name2: YamlElement? = doc.elementAt("/user/name")

// Returns null for missing paths
val missing: YamlElement? = doc.elementAt("/user/email")
println(missing)  // null
```

> **Note:** Unlike `kpointer-kxs`, this module does not provide `operator fun get(KPointer)` on
> `YamlElement`. `YamlMap` already declares `operator fun get(key: Any?): YamlElement?`, which would
> silently shadow any `KPointer`-based extension and return `null` instead of navigating by pointer.
> Use `elementAt` instead.

`YamlList` works the same way.

### Typed Accessors

When you know the shape at a path, use the typed accessors. They return `null` for absent paths
and throw `IllegalArgumentException` for type mismatches:

```kotlin
val user: YamlMap?       = doc.mapAt("/user")
val tags: YamlList?      = doc.listAt("/user/tags")
val name: YamlPrimitive? = doc.primitiveAt("/user/name")
```

Each accessor also accepts a pre-parsed `KPointer`.

### Checking Whether a Path Exists

`contains` distinguishes "absent" from "present and `YamlNull`":

```kotlin
KPointer.from("/user/name") in doc               // true
doc.contains(KPointer.from("/user/nullField"))   // true even if value is YamlNull
doc.contains(KPointer.from("/missing"))          // false
```

### Mutating a YamlMap

Call `mutate` on a `YamlMap`. It returns a new `YamlMap`; the original is unchanged:

```kotlin
val updated: YamlMap = doc.mutate {
    "/user/name"   to "Bob"
    "/user/active" to true
    "/user/age"    to 42
    "/user/ratio"  to 3.14
    "/user/temp"   to null
    remove("/user/deprecated")
}
```

Supported value types on the right-hand side of `to`: `String`, `Boolean`, `Int`, `Long`, `Float`,
`Double`, `null`, and `KpaElement` (wrap a `YamlElement` with `.toKpaElement()` to insert a
nested map or list).

### Mutating a YamlList

```kotlin
val original: YamlList = Yaml.decodeYamlListFromString("[a, b, c]")

val replaced: YamlList = original.mutate { "/1" to "B" }   // [a, B, c]
val appended: YamlList = original.mutate { "/-" to "d" }   // [a, b, c, d]
val removed:  YamlList = original.mutate { remove("/1") }  // [a, c]
```

## YAML-specific behavior

### Primitive type inference

YamlKt represents every literal value (numbers, booleans, strings) as a single `String` —
there is no preserved type tag. This module classifies primitives according to the **YAML 1.2
core schema**:

- A literal whose content is one of `true`, `True`, `TRUE`, `false`, `False`, `FALSE` is a
  boolean. (`isBoolean = true`, `booleanOrNull` returns the parsed value.)
- A literal whose content parses via `String.toLongOrNull()` or `String.toDoubleOrNull()` is a
  number. (`isNumber = true`, `longOrNull` / `doubleOrNull` return the parsed value.)
- Anything else is a string. (`isString = true`, `stringOrNull` returns the literal content.)

This means YAML 1.1 boolean spellings (`yes` / `no` / `on` / `off`) are **not** recognized as
booleans by this module — they are reported as strings. Numbers in exotic forms (hex, octal,
`.inf`, underscore-separated digits) are likewise not recognized; use YamlKt's own API on the
`backing` property if you need that.

### Compound map keys

YAML allows non-scalar keys (sequences or maps as keys). `YamlMapAdapter` filters these out:
only entries whose key is a `YamlLiteral` are visible through `KpaStruct.get` / `keys` /
`toMap` and through pointer addressing. The full `YamlMap` (with compound keys intact) remains
reachable via the adapter's `backing` property.

**A consequence:** `YamlMap.mutate { ... }` rebuilds the map from the literal-keyed snapshot, so
compound-keyed entries are silently dropped from the result. If you need to preserve compound
keys across a mutation, manipulate the `YamlMap` directly rather than through the pointer DSL.

## Supplying Adapters to Other Libraries

If you are integrating with code that consumes `KpaStruct` or `KpaList` directly, wrap a
`YamlMap` with `asKpaStruct()` or a `YamlList` with `asKpaList()`:

```kotlin
val struct: KpaStruct = ymap.asKpaStruct()
someLibrary.consume(struct)

val list: KpaList = ylist.asKpaList()
someLibrary.consume(list)
```

To convert a `KpaElement` produced by the adapter layer back into a YamlKt type, call
`toYamlElement()`:

```kotlin
val element: YamlElement = someKpaElement.toYamlElement()
```

## Changelog

See [CHANGELOG.md](../CHANGELOG.md) for release history.

## License

Licensed under the [Apache License, Version 2.0](../LICENSE).

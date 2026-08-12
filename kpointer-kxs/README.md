# kPointer for kotlinx.serialization

Provides adapter implementations for [`kotlinx.serialization`](https://github.com/Kotlin/kotlinx.serialization)
`JsonObject` and `JsonArray` values, enabling reading and mutation via JSON Pointer paths. Built on top of
[kpointer-adapter](../kpointer-adapter/README.md) — all mutation operations produce a new immutable value; the
original is unchanged.

## Supported Platforms

- JVM
- Android (minSdk 24)
- iOS (x64, arm64, simulatorArm64)
- Linux x64
- JavaScript
- WebAssembly (wasmJs)

## Dependency Setup

This library is published on [Maven Central](https://central.sonatype.com/artifact/com.commonsware.kpointer/kpointer-kxs).

> `kpointer-kxs` exposes `kpointer-adapter` and `kpointer-core` as transitive `api` dependencies. Declaring
> `kpointer-kxs` is sufficient — you do not need to add either separately.

### Direct Dependency

```kotlin
dependencies {
    implementation("com.commonsware.kpointer:kpointer-kxs:0.4.0")
}
```

### TOML

```toml
[versions]
kpointer = "0.4.0"

[libraries]
kpointer-kxs = { module = "com.commonsware.kpointer:kpointer-kxs", version.ref = "kpointer" }
```

```kotlin
dependencies {
    implementation(libs.kpointer.kxs)
}
```

## Usage

Most consumers should use the convenience extensions on `JsonObject`, `JsonArray`, and
`JsonElement` directly. These let you read and mutate kotlinx.serialization JSON values
via JSON Pointer paths without going through the adapter layer.

### Reading a Value

Use the `[]` operator with a `KPointer` to retrieve a value:

```kotlin
val obj = buildJsonObject {
    putJsonObject("user") {
        put("name", "Alice")
        put("age", 30)
    }
}

val name: JsonElement? = obj[KPointer.from("/user/name")]
println(name)  // "Alice"

// Returns null for missing paths
val missing: JsonElement? = obj[KPointer.from("/user/email")]
println(missing)  // null
```

Use `elementAt` when you want to pass a plain string instead of constructing a `KPointer`:

```kotlin
val name: JsonElement? = obj.elementAt("/user/name")
```

`JsonArray` works the same way:

```kotlin
val arr = buildJsonArray {
    addJsonObject { put("name", "Bob") }
    addJsonObject { put("name", "Carol") }
}
val second: JsonElement? = arr[KPointer.from("/1/name")]
```

### Typed Accessors

When you know the shape at a path, use the typed accessors. They return `null` for absent
paths and throw `IllegalArgumentException` for type mismatches (matching the `jsonObject` /
`jsonArray` / `jsonPrimitive` idiom from kotlinx.serialization):

```kotlin
val user: JsonObject?    = obj.objectAt("/user")
val tags: JsonArray?     = obj.arrayAt("/user/tags")
val name: JsonPrimitive? = obj.primitiveAt("/user/name")
```

Each accessor also accepts a pre-parsed `KPointer`:

```kotlin
val pointer = KPointer.from("/user/name")
val name: JsonPrimitive? = obj.primitiveAt(pointer)
```

### Checking Whether a Path Exists

`contains` distinguishes "absent" from "present and `JsonNull`":

```kotlin
val obj = buildJsonObject {
    putJsonObject("user") {
        put("name", "Alice")
        put("nullField", JsonNull)
    }
}

KPointer.from("/user/name") in obj      // true
obj.contains(KPointer.from("/user/nullField"))  // true even if value is JsonNull
obj.contains(KPointer.from("/missing"))         // false
```

### Mutating a JsonObject

Call `mutate` on a `JsonObject`. It returns a new `JsonObject`; the original is unchanged:

```kotlin
val updated: JsonObject = obj.mutate {
    "/user/name"   to "Bob"
    "/user/active" to true
    "/user/age"    to 42
    "/user/ratio"  to 3.14
    "/user/temp"   to null
    remove("/user/deprecated")
}
```

Supported value types on the right-hand side of `to`: `String`, `Boolean`, `Int`, `Long`,
`Float`, `Double`, `null`, and `KpaElement` (wrap a `JsonElement` with `.toKpaElement()`
to insert a nested object or array).

Use a pre-parsed `KPointer` as the receiver to avoid re-parsing on each call:

```kotlin
val pointer = KPointer.from("/user/name")
val updated = obj.mutate { pointer to "Carol" }
```

### Mutating a JsonArray

```kotlin
val original = buildJsonArray { add("a"); add("b"); add("c") }

// Replace element at index 1
val replaced: JsonArray = original.mutate { "/1" to "B" }
// ["a", "B", "c"]

// Append using the RFC 6901 "-" segment
val appended: JsonArray = original.mutate { "/-" to "d" }
// ["a", "b", "c", "d"]

// Remove element at index 1
val removed: JsonArray = original.mutate { remove("/1") }
// ["a", "c"]
```

### Nested Paths

Both `mutate` variants navigate arbitrarily deep paths in a single call:

```kotlin
// Deep set in a JsonObject
val obj = buildJsonObject {
    putJsonObject("address") { put("city", "Springfield") }
}.mutate {
    "/address/city" to "Shelbyville"
}

// Deep set in a JsonArray
val arr = buildJsonArray {
    addJsonArray { add("x"); add("y") }
}.mutate {
    "/0/1" to "Z"
}
// [["x", "Z"]]
```

### Removing Entries

```kotlin
val obj = buildJsonObject {
    put("keep", "yes")
    put("remove", "me")
}.mutate {
    remove("/remove")
    // or: remove(KPointer.from("/remove"))
}
// { "keep": "yes" }

val arr = buildJsonArray { add("a"); add("b"); add("c") }.mutate {
    remove("/1")
}
// ["a", "c"]
```

Removing a key that does not exist throws `IllegalArgumentException`. Removing an
out-of-bounds array index throws `IndexOutOfBoundsException`.

## Serializing a KpaPrimitive

`KpaPrimitiveSerializer` bridges a backing-neutral `KpaPrimitive` (from `kpointer-adapter`) to a
kotlinx JSON primitive, so it can appear inside a `@Serializable` model with a plain
`@Serializable(with = …)` reference:

```kotlin
@Serializable
class Series(val values: List<@Serializable(with = KpaPrimitiveSerializer::class) KpaPrimitive>)

val encoded: JsonElement = Json.encodeToJsonElement(Series(listOf(SimplePrimitive(28L), SimplePrimitive("y"))))
// {"values":[28,"y"]}
```

An integral `KpaPrimitive` encodes as an integer (`28`, not `28.0`); this fidelity holds regardless
of which adapter produced the value, since encoding goes through `KpaPrimitive`'s typed accessors
rather than any one adapter's own JSON representation. Like kotlinx's own `JsonPrimitive` serializer,
it only works with a `Json` format — using it with another format throws.

## Supplying Adapters to Other Libraries

If you are integrating with code that consumes `KpaStruct` or `KpaList` directly — for
instance, a generic adapter-based library built on top of `kpointer-adapter` — wrap a
`JsonObject` with `asKpaStruct()` or a `JsonArray` with `asKpaList()`:

```kotlin
val struct: KpaStruct = obj.asKpaStruct()
someLibrary.consume(struct)

val list: KpaList = arr.asKpaList()
someLibrary.consume(list)
```

To convert a `KpaElement` produced by the adapter layer back into a kotlinx.serialization
type, call `toJsonElement()`:

```kotlin
val element: JsonElement = someKpaElement.toJsonElement()
```

## Changelog

See [CHANGELOG.md](../CHANGELOG.md) for release history.

## License

Licensed under the [Apache License, Version 2.0](../LICENSE).

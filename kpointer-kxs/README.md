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
    implementation("com.commonsware.kpointer:kpointer-kxs:0.1.0")
}
```

### TOML

```toml
[versions]
kpointer = "0.1.0"

[libraries]
kpointer-kxs = { module = "com.commonsware.kpointer:kpointer-kxs", version.ref = "kpointer" }
```

```kotlin
dependencies {
    implementation(libs.kpointer.kxs)
}
```

## Usage

Wrap a `JsonObject` with `asKpaStruct()` or a `JsonArray` with `asKpaList()` to obtain an adapter. The adapter
supports navigation and mutation via `KPointer` paths. Call `toJsonElement()` on any adapter or result element to
convert back to a kotlinx.serialization `JsonElement`.

### Reading with a Pointer

```kotlin
val obj = buildJsonObject {
    putJsonObject("user") {
        put("name", "Alice")
        put("age", 30)
    }
}

// Navigate to a value; result is a KpaElement?
val nameElem: KpaElement? = obj.asKpaStruct()[KPointer.from("/user/name")]

// Convert to JsonElement when you need kotlinx.serialization types
val name: JsonElement? = nameElem?.toJsonElement()
println(name)  // "Alice"

// Returns null for missing paths
val missing: KpaElement? = obj.asKpaStruct()[KPointer.from("/user/email")]
println(missing)  // null

val arr = buildJsonArray {
    addJsonObject { put("name", "Bob") }
    addJsonObject { put("name", "Carol") }
}
val second: KpaElement? = arr.asKpaList()[KPointer.from("/1/name")]
```

### Mutating a JsonObject

Call `asKpaStruct()` to wrap a `JsonObject`, apply changes with `mutate()`, then call `toJsonElement()` to
retrieve the updated `JsonObject`:

```kotlin
val original = buildJsonObject { put("count", 1) }

// Supported value types: String, Boolean, Int, Long, Float, Double, null, KpaElement
val updated = original.asKpaStruct().mutate {
    "/name"    to "Alice"
    "/active"  to true
    "/count"   to 42
    "/ratio"   to 3.14
    "/deleted" to null
}.toJsonElement() as JsonObject
// original is unchanged; updated contains all the new values

// KPointer receiver form (avoids re-parsing the pointer string on each call)
val pointer = KPointer.from("/name")
val updated2 = original.asKpaStruct().mutate {
    pointer to "Bob"
}.toJsonElement() as JsonObject
```

### Mutating a JsonArray

```kotlin
val original = buildJsonArray { add("a"); add("b"); add("c") }

// Replace element at index 1
val replaced = original.asKpaList().mutate { "/1" to "B" }.toJsonElement() as JsonArray
// ["a", "B", "c"]

// Append using the RFC 6901 "-" segment
val appended = original.asKpaList().mutate { "/-" to "d" }.toJsonElement() as JsonArray
// ["a", "b", "c", "d"]
```

### Nested Paths

```kotlin
// Deep set in a JsonObject
val obj = buildJsonObject {
    putJsonObject("address") {
        put("city", "Springfield")
    }
}.asKpaStruct().mutate {
    "/address/city" to "Shelbyville"
}.toJsonElement() as JsonObject

// Deep set in a JsonArray
val arr = buildJsonArray {
    addJsonArray { add("x"); add("y") }
}.asKpaList().mutate {
    "/0/1" to "Z"
}.toJsonElement() as JsonArray
// [["x", "Z"]]
```

### Removing Entries

```kotlin
val obj = buildJsonObject {
    put("keep", "yes")
    put("remove", "me")
}.asKpaStruct().mutate {
    remove("/remove")
    // or: remove(KPointer.from("/remove"))
}.toJsonElement() as JsonObject
// { "keep": "yes" }

val arr = buildJsonArray { add("a"); add("b"); add("c") }.asKpaList().mutate {
    remove("/1")
}.toJsonElement() as JsonArray
// ["a", "c"]
```

Removing a key that does not exist throws `IllegalArgumentException`. Removing an out-of-bounds array index
throws `IndexOutOfBoundsException`.

## Changelog

See [CHANGELOG.md](../CHANGELOG.md) for release history.

## License

Licensed under the [Apache License, Version 2.0](../LICENSE).

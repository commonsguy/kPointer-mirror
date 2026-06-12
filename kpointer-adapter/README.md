# KPointer Adapter

A generic adapter API that decouples [KPointer](../kpointer-core/README.md) navigation and mutation from any
specific object tree representation. Provides the core interfaces (`KpaStruct`, `KpaList`, `KpaPrimitive`,
`KpaElementFactory`) and pointer-based `get` and `mutate` operations that work with any conforming adapter.

For most use cases, you do not depend on this module directly — the
[kpointer-kxs](../kpointer-kxs/README.md) module provides ready-made adapters for
`kotlinx.serialization` types and re-exports this module transitively.

Depend on `kpointer-adapter` directly only when:
- implementing a custom adapter for a different object tree, or
- writing generic code that must work with any adapter family.

## Supported Platforms

- JVM
- Android (minSdk 24)
- iOS (x64, arm64, simulatorArm64)
- Linux x64
- JavaScript
- WebAssembly (wasmJs)

## Dependency Setup

This library is published on [Maven Central](https://central.sonatype.com/artifact/com.commonsware.kpointer/kpointer-adapter).

### Direct Dependency

```kotlin
dependencies {
    implementation("com.commonsware.kpointer:kpointer-adapter:0.1.0")
}
```

### TOML

```toml
[versions]
kpointer = "0.1.0"

[libraries]
kpointer-adapter = { module = "com.commonsware.kpointer:kpointer-adapter", version.ref = "kpointer" }
```

```kotlin
dependencies {
    implementation(libs.kpointer.adapter)
}
```

## Core Interfaces

| Interface | Role |
|-----------|------|
| `KpaElement` | Sealed parent of all addressable value types |
| `KpaStruct` | Object-shaped node addressable by string keys |
| `KpaList` | Array-shaped node addressable by integer indices |
| `KpaPrimitive` | Leaf value (string, number, boolean, null) |
| `KpaElementFactory` | Per-adapter factory for creating primitives and rebuilding structs/lists |

## Reading with a Pointer

Both `KpaStruct` and `KpaList` have a `get` operator that accepts a `KPointer`:

```kotlin
// obj is a KpaStruct (e.g. a JsonObjectAdapter from kpointer-kxs)
val elem: KpaElement? = obj[KPointer.from("/user/name")]

// arr is a KpaList (e.g. a JsonArrayAdapter from kpointer-kxs)
val item: KpaElement? = arr[KPointer.from("/1")]

// Returns the receiver itself for the root pointer
val root: KpaElement? = obj[KPointer.ROOT]  // same instance as obj
```

Returns `null` when a key is absent along the path. Throws `IllegalStateException` if an
intermediate segment lands on a `KpaPrimitive`.

## Mutating with a Pointer

Both `KpaStruct` and `KpaList` have a `mutate` extension function that accepts a DSL block.
Mutations are non-destructive — the original is unchanged, and a new value is returned.

### Mutating a KpaStruct

```kotlin
val updated: KpaStruct = original.mutate {
    "/name"    to "Alice"
    "/active"  to true
    "/count"   to 42
    "/ratio"   to 3.14
    "/deleted" to null
}

// KPointer receiver form (avoids re-parsing the pointer string on each call)
val pointer = KPointer.from("/name")
val updated2: KpaStruct = original.mutate {
    pointer to "Bob"
}
```

Supported value types on the right-hand side of `to`: `String`, `Boolean`, `Int`, `Long`, `Float`, `Double`,
`null`, and `KpaElement`.

### Mutating a KpaList

```kotlin
val updated: KpaList = original.mutate {
    "/1" to "B"       // replace element at index 1
    "/-" to "d"       // append via the RFC 6901 "-" segment
}
```

### Removing Entries

```kotlin
// From a KpaStruct
val updated: KpaStruct = original.mutate {
    remove("/key")
    // or: remove(KPointer.from("/key"))
}

// From a KpaList
val updated: KpaList = original.mutate {
    remove("/1")
}
```

Removing a key that is absent from a struct throws `IllegalArgumentException`. Removing an out-of-bounds array
index throws `IndexOutOfBoundsException`.

## Implementing a Custom Adapter

To integrate a different JSON library, implement `KpaStruct`, `KpaList`, `KpaPrimitive`, and `KpaElementFactory`
for that library's types.

```kotlin
// Minimal example skeleton
class MyObjectAdapter(val backing: MyJsonObject) : KpaStruct {
    override fun get(key: String): KpaElement? = backing[key]?.toKpaElement()
    override fun contains(key: String): Boolean = key in backing
    override val keys: Set<String> get() = backing.keys()
    override fun toMap(): Map<String, KpaElement> = backing.entries().associate { it.key to it.value.toKpaElement() }
    override val factory: KpaElementFactory get() = MyElementFactory
}

// … plus MyListAdapter, MyPrimitiveAdapter, MyElementFactory
```

## Changelog

See [CHANGELOG.md](../CHANGELOG.md) for release history.

## License

Licensed under the [Apache License, Version 2.0](../LICENSE).

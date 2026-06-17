# kPointer

Kotlin Multiplatform libraries for [RFC 6901](https://www.rfc-editor.org/rfc/rfc6901) JSON Pointer support.

Provides parsing, navigation, and manipulation of JSON Pointer and related expressions, a generic adapter API for integrating
any object tree representation, and a complete implementation for [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) JSON structures.

Supports JVM, Android, iOS, Linux, JavaScript, and WebAssembly targets.

This started as the [cw-json](https://codeberg.org/commonsguy/cw-json) project. The scope grew past JSON, and so a new repository and new Maven coordinates seemed wise.

## Modules

| Module                                             | Description                                                               |
|----------------------------------------------------|---------------------------------------------------------------------------|
| [kpointer-core](kpointer-core/README.md)           | RFC 6901 JSON Pointer parsing, navigation, and manipulation               |
| [kpointer-adapter](kpointer-adapter/README.md)     | Generic adapter API for using JSON Pointer with any JSON representation   |
| [kpointer-kxs](kpointer-kxs/README.md)             | Read and mutate `kotlinx.serialization` JSON structures via JSON Pointers |
| [kpointer-yamlkt](kpointer-yamlkt/README.md)       | Read and mutate YamlKt `YamlMap` and `YamlList` structures via JSON Pointers |
| [kpointer-ksoup](kpointer-ksoup/README.md)         | Read KSoup HTML and XML documents (elements and attributes) via JSON Pointers |

## Migrating from cw-json

kPointer supersedes the [cw-json](https://codeberg.org/commonsguy/cw-json) library. The API surface is mostly the same;
the changes below cover everything that requires a code edit.

### Dependencies

Replace the two cw-json artifacts with their kPointer equivalents:

| Remove | Add |
|--------|-----|
| `com.commonsware.json:kmp-jsonpointer` | `com.commonsware.kpointer:kpointer-core` |
| `com.commonsware.json:kmp-jsonpointer-kxs` | `com.commonsware.kpointer:kpointer-kxs` |

`kpointer-kxs` pulls in `kpointer-adapter` and `kpointer-core` transitively, so if you only use the
kotlinx.serialization extensions you need only the one artifact.

### Class rename: `JsonPointer` → `KPointer`

The pointer class was renamed from `JsonPointer` to `KPointer` and moved to a new package.

| cw-json | kPointer |
|---------|----------|
| `import com.commonsware.json.pointer.JsonPointer` | `import com.commonsware.kpointer.KPointer` |
| `JsonPointer.from(path)` | `KPointer.from(path)` |
| `JsonPointer.fromJsonPointer(path)` | `KPointer.fromKPointer(path)` |
| `JsonPointer.fromFragment(fragment)` | `KPointer.fromFragment(fragment)` |
| `JsonPointer.fromDotNotation(path)` | `KPointer.fromDotNotation(path)` |
| `JsonPointer.ROOT` | `KPointer.ROOT` |

All other members (`isRoot`, `depth`, `parent`, `get(index)`, `+`, `-`, `toString`, `toFragment`,
`toDotNotation`, `pop`) are unchanged.

`getSegment(index)` was already deprecated in cw-json in favour of `get(index)`; update any remaining
call sites now.

### kxs package and imports

The kotlinx.serialization extensions moved to a new package. Update the import:

```kotlin
// before
import com.commonsware.json.pointer.kxs.*

// after
import com.commonsware.kpointer.kxs.*
```

### kxs mutation DSL scope types

The DSL scope classes were renamed. This only affects code that references the types explicitly (e.g.
a helper function that takes a scope as a parameter):

| cw-json | kPointer |
|---------|----------|
| `JsonObjectMutationScope` | `KpaStructMutationScope` |
| `JsonArrayMutationScope` | `KpaListMutationScope` |

Call sites that use the `mutate { ... }` lambda directly require no change beyond updating the import.

### New APIs

kPointer adds several extensions that cw-json did not provide. See [the module `README`](kpointer-kxs/README.md) for details.

## Additional Documentation

- Dokka documentation generated from the KDocs can be found [here](https://docs.commonsware.com/kpointer).
- See [CHANGELOG.md](CHANGELOG.md) for release history.
- See [CONTRIBUTING.md](CONTRIBUTING.md) for details about how to contribute changes to this project.

## License

This project is licensed under the [Apache License, Version 2.0](LICENSE).

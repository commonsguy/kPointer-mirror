# kPointer

Kotlin Multiplatform libraries for [RFC 6901](https://www.rfc-editor.org/rfc/rfc6901) JSON Pointer support.

Provides parsing, navigation, and manipulation of JSON Pointer and related expressions, a generic adapter API for integrating
any object tree representation, and a complete implementation for [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) JSON structures.

Supports JVM, Android, iOS, Linux, JavaScript, and WebAssembly targets.

## Modules

| Module                                             | Description                                                               |
|----------------------------------------------------|---------------------------------------------------------------------------|
| [kpointer-core](kpointer-core/README.md)           | RFC 6901 JSON Pointer parsing, navigation, and manipulation               |
| [kpointer-adapter](kpointer-adapter/README.md)     | Generic adapter API for using JSON Pointer with any JSON representation   |
| [kpointer-kxs](kpointer-kxs/README.md)             | Read and mutate `kotlinx.serialization` JSON structures via JSON Pointers |

## Dokka and KDocs

Dokka documentation generated from the KDocs can be found [here](https://docs.commonsware.com/kpointer).

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for release history.

## Contributions

See [CONTRIBUTING.md](CONTRIBUTING.md) for details about how to contribute changes to this project.

## License

This project is licensed under the [Apache License, Version 2.0](LICENSE).

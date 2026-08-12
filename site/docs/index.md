---
icon: lucide/pointer
---

# kPointer

**kPointer** is a family of Kotlin Multiplatform libraries for
[RFC 6901](https://www.rfc-editor.org/rfc/rfc6901) JSON Pointer support,. It provides parsing,
navigation, and manipulation of JSON Pointer (and related) expressions, a generic adapter API for
integrating any object-tree representation, and ready-made implementations for
[kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) JSON,
[YamlKt](https://github.com/him188/yamlkt) YAML, and [KSoup](https://github.com/fleeksoft/ksoup)
HTML/XML.

A *JSON Pointer* is a compact string that addresses a single value inside a tree — `/user/name`,
`/items/0/price`, `/a~1b` — much like a filesystem path addresses a file. kPointer lets you parse
those strings, walk them across a document, and produce new documents by setting or removing the
value at a path.

kPointer also supports:

- JSON Pointer fragment notation
- Relative JSON Pointer
- "JavaScript access path", approximately how JavaScript code would traverse the object tree (e.g., `foo.bar`, `foo[3].bar`)

Supports JVM, Android, iOS, Linux, JavaScript, and WebAssembly targets (see each module for its
exact target list).

!!! note "Migrating from cw-json?"

    kPointer supersedes the [cw-json](https://codeberg.org/commonsguy/cw-json) library. The API
    surface is mostly the same; the class rename (`JsonPointer` → `KPointer`) and the other
    edits you need are documented in the project
    [`README`](https://codeberg.org/commonsguy/kpointer/src/branch/main/README.md#migrating-from-cw-json).

## Modules

| Module | What it does | API Docs | Source |
|--------|--------------|----------|--------|
| `kpointer-core` | RFC 6901 pointer parsing, segment access, and pointer arithmetic. No document model. | [API](/api/) | [Codeberg](https://codeberg.org/commonsguy/kpointer/src/branch/main/kpointer-core) |
| `kpointer-adapter` | A generic adapter API (`KpaStruct`, `KpaList`, `KpaPrimitive`) plus pointer-based `get` / `mutate`, decoupled from any concrete tree representation. | [API](/api/) | [Codeberg](https://codeberg.org/commonsguy/kpointer/src/branch/main/kpointer-adapter) |
| `kpointer-kxs` | Adapters and convenience extensions for `kotlinx.serialization` `JsonObject` / `JsonArray`. | [API](/api/) | [Codeberg](https://codeberg.org/commonsguy/kpointer/src/branch/main/kpointer-kxs) |
| `kpointer-yamlkt` | Adapters and convenience extensions for YamlKt `YamlMap` / `YamlList`. | [API](/api/) | [Codeberg](https://codeberg.org/commonsguy/kpointer/src/branch/main/kpointer-yamlkt) |
| `kpointer-ksoup` | Read-only adapters exposing KSoup HTML/XML documents as pointer-addressable trees. | [API](/api/) | [Codeberg](https://codeberg.org/commonsguy/kpointer/src/branch/main/kpointer-ksoup) |

If you only need to parse and manipulate pointer *strings*, depend on `kpointer-core` alone. If you
want to read or mutate a *document*, pick the adapter module that matches your representation — each
one pulls in `kpointer-adapter` and `kpointer-core` transitively.

## Where to next

<div class="grid cards" markdown>

- :material-map-marker-path: **[Creating pointers](usage/pointers.md)** — build and manipulate
  `KPointer` values from RFC 6901, fragment, and JavaScript access path strings.
- :material-file-tree: **[The document model](usage/document-model.md)** — understand
  `KpaStruct`, `KpaList`, and `KpaPrimitive`: how kPointer represents document nodes across all
  adapter families.
- :material-code-json: **[Working with JSON](usage/json.md)** — read and mutate
  kotlinx.serialization documents by pointer.
- :material-file-document-outline: **[Working with YAML](usage/yaml.md)** — the same, for YamlKt.
- :material-language-html5: **[Working with XML & HTML](usage/xml-html.md)** — address KSoup trees
  by pointer.
- :material-puzzle: **[Custom adapters](usage/custom-adapters.md)** — teach kPointer about your own
  tree type.
- :material-swap-horizontal: **[Porting to another language](porting/index.md)** — the
  language-agnostic conformance suite and how to build a workalike.

</div>

The full generated API documentation is in the [API Reference](api-reference.md).

## License

kPointer is licensed under the [Apache License, Version 2.0](https://codeberg.org/commonsguy/kpointer/src/branch/main/LICENSE).

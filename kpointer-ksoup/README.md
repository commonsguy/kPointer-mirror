# kpointer-ksoup

Read HTML and XML documents — parsed by [KSoup](https://github.com/fleeksoft/ksoup) — using
[RFC 6901](https://www.rfc-editor.org/rfc/rfc6901) JSON Pointers.

This module adapts a KSoup `Element` (including a `Document`) to the kPointer adapter model:

- An element is a struct (`KpaStruct`).
- A struct's keys are the element's attribute names (excluding KSoup-internal attributes) followed by the
  distinct tag names of its child elements.
- When an attribute and a child element share a name, the **attribute wins**.
- An attribute value is a string primitive (`KpaPrimitive`).
- A child tag that occurs once is a nested struct; a child tag that occurs two or more times is a list
  (`KpaList`) of those elements in document order.

This module is **read-only**: there is no mutation DSL. **Text nodes are not yet supported** — only element
structure and attributes are addressable.

## Supported Platforms

- JVM
- Android (minSdk 24)
- iOS (x64, arm64, simulatorArm64)
- Linux x64
- JavaScript
- WebAssembly (wasmJs)

## Dependency Setup

This library is published on [Maven Central](https://central.sonatype.com/artifact/com.commonsware.kpointer/kpointer-ksoup).

> `kpointer-ksoup` exposes `kpointer-adapter` and the KSoup library as transitive `api` dependencies.
> Declaring `kpointer-ksoup` is sufficient — you do not need to add either separately.

### Direct Dependency

```kotlin
dependencies {
    implementation("com.commonsware.kpointer:kpointer-ksoup:0.4.0")
}
```

### TOML

```toml
[versions]
kpointer = "0.4.0"

[libraries]
kpointer-ksoup = { module = "com.commonsware.kpointer:kpointer-ksoup", version.ref = "kpointer" }
```

```kotlin
dependencies {
    implementation(libs.kpointer.ksoup)
}
```

## Example

Given this XML:

```xml
<foo>
    <bar goo="baz" />
</foo>
```

```kotlin
import com.commonsware.kpointer.ksoup.*
import com.fleeksoft.ksoup.Ksoup

val doc = Ksoup.parseXml("<foo><bar goo=\"baz\"/></foo>")

doc.structAt("/foo/bar")          // KpaStruct with a single "goo" key
doc.primitiveAt("/foo/bar/goo")   // KpaPrimitive
doc.attributeAt("/foo/bar/goo")   // "baz"
doc.elementNodeAt("/foo/bar")     // the native KSoup Element <bar>
```

- `/foo` is a struct with a single `bar` key.
- `/foo/bar` is a struct with a single `goo` key.
- `/foo/bar/goo` is the string primitive `baz`.

## HTML

`Ksoup.parse(html)` wraps content in `html/head/body`, so address from the element you want — for example
`doc.body()?.structAt("/foo")`. `Ksoup.parseXml(xml)` adds no wrapper.

## `=`-prefixed accessors

A path segment beginning with `=` is a reserved synthetic accessor rather than an attribute or child
tag name. An XML or HTML attribute name can never contain `=` (HTML uses it to separate a name from its
value), so in well-formed markup these never collide with real content. (Only malformed HTML — a stray
`=` before an attribute name — could produce such an attribute; if one exactly matches a reserved word
below, or begins with `=child:`, it is shadowed and unreachable by that exact name.)

A trailing segment from this set resolves to a string primitive derived from the element:

| Segment | KSoup method | Meaning |
|---------|--------------|---------|
| `=ownText` | `ownText()` | Direct text nodes only, normalized |
| `=text` | `text()` | Combined text of the element and descendants, normalized |
| `=wholeText` | `wholeText()` | Combined text, original whitespace preserved |
| `=wholeOwnText` | `wholeOwnText()` | Direct text nodes only, original whitespace preserved |
| `=html` | `html()` | Serialized inner markup (an opaque string, not a re-parsed tree) |
| `=outerHtml` | `outerHtml()` | Serialized markup including the element's own tags |

For example, given `<p>Hello <b>there</b> now!</p>`:

```kotlin
val doc = Ksoup.parseXml("<p>Hello <b>there</b> now!</p>")

doc.primitiveAt("/p/=ownText")?.renderedString()   // "Hello  now!"
doc.primitiveAt("/p/=text")?.renderedString()       // "Hello there now!"

// Or via the dedicated extensions, which take the path to the element itself:
doc.ownTextAt("/p")   // "Hello  now!"
doc.textAt("/p")      // "Hello there now!"
doc.htmlAt("/p")      // "Hello <b>there</b> now!"
doc.outerHtmlAt("/p") // "<p>Hello <b>there</b> now!</p>"
```

The dedicated extensions are `ownTextAt`, `textAt`, `wholeTextAt`, `wholeOwnTextAt`, `htmlAt`, and `outerHtmlAt`
(each with `String` and `KPointer` overloads). They return `null` when the path does not resolve to a
single element.

### Forcing a child element with `=child:`

By default an attribute wins over a like-named child element. A segment of the form `=child:NAME`
resolves to the child element(s) named `NAME` instead, ignoring any attribute of that name. It follows
the same single-vs-repeat rule as a plain name — one match is a struct, two or more is a list.

```kotlin
// <foo bar="attrval"><bar baz="x"/></foo>
doc.attributeAt("/foo/bar")              // "attrval"  (attribute wins by default)
doc.structAt("/foo/=child:bar")          // the <bar> child element
doc.attributeAt("/foo/=child:bar/baz")   // "x"
```

These synthetic accessors are resolvable via `get()`/`contains()` and path navigation, but they are
**not** listed in `keys` or `toMap()` — iteration reflects only real attributes and child tags.

### Shape-stable child lists with `=children:`

A plain child key is shape-dependent: `/list/item` is a struct when there is one `item` child but a list
when there are several (see [Note on shape](#note-on-shape)). A segment of the form `=children:NAME` removes
that ambiguity: when it resolves, it is **always** a list of the child elements named `NAME`, in document
order — never a single struct. Like `=child:`, it ignores a like-named attribute, and like every other
accessor it resolves to `null` when there is no match.

```kotlin
// <root><item/><item/></root>     -> list of size 2
// <root><item/></root>            -> list of size 1
// <root/>                         -> null (no item children)
doc.listAt("/root/=children:item")
```

Because it resolves to `null` when absent, `"=children:NAME" in element` is `true` exactly when at least one
child is named `NAME`. Like the other synthetic accessors, `=children:` keys are **not** listed in `keys` or
`toMap()`.

## Note on shape

Because lists arise only from repeated sibling tags, the shape at a key is data-dependent: `/list/item` is a
struct when there is a single `item` child but a list when there are several. Use `=children:item` when you
want a list regardless of the child count.

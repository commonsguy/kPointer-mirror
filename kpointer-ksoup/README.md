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

## Note on shape

Because lists arise only from repeated sibling tags, the shape at a key is data-dependent: `/list/item` is a
struct when there is a single `item` child but a list when there are several.

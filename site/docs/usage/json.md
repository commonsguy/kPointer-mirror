# Working with JSON

The `kpointer-kxs` module reads and mutates
[kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) `JsonObject` and
`JsonArray` values by JSON Pointer. It is built on [`kpointer-adapter`](custom-adapters.md), but for
everyday use you work through convenience extensions on the kotlinx.serialization types directly —
you rarely touch the adapter layer.

Every mutation produces a **new** immutable value; the original is unchanged.

!!! info "One dependency is enough"

    `kpointer-kxs` exposes `kpointer-adapter` and `kpointer-core` as transitive `api` dependencies.
    Declaring `kpointer-kxs` gives you `KPointer`, the adapter interfaces, and the JSON extensions
    all at once. See the [Usage Overview](index.md#adding-a-dependency) for the coordinates.

## Reading a value

Use the `[]` operator with a `KPointer`, or `elementAt` with a plain string:

```kotlin
val obj = buildJsonObject {
    putJsonObject("user") {
        put("name", "Alice")
        put("age", 30)
    }
}

val name: JsonElement? = obj[KPointer.from("/user/name")]
println(name)   // "Alice"

// elementAt takes a string and parses the pointer for you
val same: JsonElement? = obj.elementAt("/user/name")

// Absent paths yield null
println(obj.elementAt("/user/email"))   // null
```

`JsonArray` works identically, with integer segments addressing elements:

```kotlin
val arr = buildJsonArray {
    addJsonObject { put("name", "Bob") }
    addJsonObject { put("name", "Carol") }
}
val second: JsonElement? = arr[KPointer.from("/1/name")]   // "Carol"
```

## Typed accessors

When you know the shape at a path, the typed accessors return that type directly. They return `null`
for an absent path and throw `IllegalArgumentException` on a type mismatch — matching the
`jsonObject` / `jsonArray` / `jsonPrimitive` idiom of kotlinx.serialization:

```kotlin
val user: JsonObject?    = obj.objectAt("/user")
val tags: JsonArray?     = obj.arrayAt("/user/tags")
val name: JsonPrimitive? = obj.primitiveAt("/user/name")
```

Each accessor also accepts a pre-parsed `KPointer`, which avoids re-parsing the string on repeated
calls:

```kotlin
val pointer = KPointer.from("/user/name")
val name: JsonPrimitive? = obj.primitiveAt(pointer)
```

## Checking whether a path exists

`contains` distinguishes "absent" from "present but `JsonNull`":

```kotlin
val obj = buildJsonObject {
    putJsonObject("user") {
        put("name", "Alice")
        put("nullField", JsonNull)
    }
}

KPointer.from("/user/name") in obj                 // true
obj.contains(KPointer.from("/user/nullField"))     // true, even though the value is JsonNull
obj.contains(KPointer.from("/missing"))            // false
```

## Mutating a JsonObject

Call `mutate` and return the new object. Inside the block, `"/path" to value` sets (creating or
replacing) and `remove("/path")` deletes:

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

The supported right-hand-side types are `String`, `Boolean`, `Int`, `Long`, `Float`, `Double`,
`null`, and [`KpaElement`](document-model.md). To insert a nested object or array, wrap a
`JsonElement` with `.toKpaElement()`:

```kotlin
val nested = buildJsonObject { put("city", "Springfield") }
val updated = obj.mutate { "/user/address" to nested.toKpaElement() }
```

A pre-parsed `KPointer` works as the receiver of `to` as well:

```kotlin
val pointer = KPointer.from("/user/name")
val updated = obj.mutate { pointer to "Carol" }
```

## Mutating a JsonArray

Integer segments address elements; the RFC 6901 `-` segment appends:

```kotlin
val original = buildJsonArray { add("a"); add("b"); add("c") }

val replaced: JsonArray = original.mutate { "/1" to "B" }    // ["a", "B", "c"]
val appended: JsonArray = original.mutate { "/-" to "d" }    // ["a", "b", "c", "d"]
val removed:  JsonArray = original.mutate { remove("/1") }   // ["a", "c"]
```

## Nested paths

Both `mutate` variants navigate arbitrarily deep in a single call:

```kotlin
// Deep set in an object
val obj = buildJsonObject {
    putJsonObject("address") { put("city", "Springfield") }
}.mutate {
    "/address/city" to "Shelbyville"
}

// Deep set in an array
val arr = buildJsonArray {
    addJsonArray { add("x"); add("y") }
}.mutate {
    "/0/1" to "Z"
}
// [["x", "Z"]]
```

Removing a key that does not exist throws `IllegalArgumentException`; removing an out-of-bounds array
index throws `IndexOutOfBoundsException`.

## Serializing a KpaPrimitive

`KpaPrimitiveSerializer` bridges a backing-neutral [`KpaPrimitive`](document-model.md) to a kotlinx
JSON primitive, so it can appear inside a `@Serializable` model with a plain `@Serializable(with =
…)` reference:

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

Decoding is the mirror operation — it always produces a `JsonPrimitiveAdapter`, regardless of which
adapter produced the surrounding structure:

```kotlin
val series = Json.decodeFromString<Series>("""{"values":[28,"y"]}""")
series.values[0].longOrNull   // 28
```

## Handing adapters to other libraries

If you are integrating with generic code that consumes [`KpaStruct` or `KpaList`](document-model.md)
directly, wrap a `JsonObject` with `asKpaStruct()` or a `JsonArray` with `asKpaList()`:

```kotlin
val struct: KpaStruct = obj.asKpaStruct()
someLibrary.consume(struct)
```

To convert a `KpaElement` produced by the adapter layer back into a kotlinx.serialization type, call
`toJsonElement()`:

```kotlin
val element: JsonElement = someKpaElement.toJsonElement()
```

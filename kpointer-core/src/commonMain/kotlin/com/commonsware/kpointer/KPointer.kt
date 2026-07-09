package com.commonsware.kpointer

import dev.drewhamilton.poko.Poko
import kotlin.jvm.JvmInline
import kotlin.text.iterator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

private const val EMPTY = ""

private val FRAGMENT_SAFE: Set<Int> = buildSet {
  for (c in 'A'..'Z') add(c.code)
  for (c in 'a'..'z') add(c.code)
  for (c in '0'..'9') add(c.code)
  for (c in "-._~!\$&'()*+,;=:@/?") add(c.code)
}

private const val HEX = "0123456789ABCDEF"
private const val BYTE_MASK = 0xFF
private const val HEX_SHIFT_HIGH = 4
private const val HEX_MASK_LOW = 0xF
private const val HEX_RADIX = 16
private const val PERCENT_ESCAPE_LENGTH = 3

private inline fun requireOrThrow(condition: Boolean, exception: () -> IllegalArgumentException) {
  if (!condition) throw exception()
}

private fun Char.hexDigitOrThrow(position: Int): Int =
  digitToIntOrNull(HEX_RADIX)
    ?: throw FragmentMalformedPercentEncoding("Invalid percent-encoding in fragment at index $position: '$this'")

private fun percentEncodeFragment(pointer: String): String {
  val sb = StringBuilder()

  for (b in pointer.encodeToByteArray()) {
    val unsigned = b.toInt() and BYTE_MASK

    if (unsigned in FRAGMENT_SAFE) {
      sb.append(unsigned.toChar())
    } else {
      sb.append('%')
      sb.append(HEX[unsigned ushr HEX_SHIFT_HIGH])
      sb.append(HEX[unsigned and HEX_MASK_LOW])
    }
  }

  return sb.toString()
}

private fun percentDecodeFragment(encoded: String): String {
  val bytes = mutableListOf<Byte>()
  var i = 0

  while (i < encoded.length) {
    if (encoded[i] == '%') {
      if (i + 2 >= encoded.length)
        throw FragmentMalformedPercentEncoding("Truncated percent-encoding in fragment at index $i")
      val hi = encoded[i + 1].hexDigitOrThrow(i + 1)
      val lo = encoded[i + 2].hexDigitOrThrow(i + 2)
      bytes.add(((hi shl HEX_SHIFT_HIGH) or lo).toByte())
      i += PERCENT_ESCAPE_LENGTH
    } else {
      bytes.addAll(encoded[i].toString().encodeToByteArray().toList())
      i++
    }
  }

  return bytes.toByteArray().decodeToString()
}

/** The result of applying a Relative JSON Pointer (see [KPointer.plus]). */
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
public sealed interface RelativePointerResult {

  /**
   * The relative pointer navigated to a specific location within the document.
   *
   * @property pointer The resolved absolute [KPointer].
   */
  @Poko public class Pointer(public val pointer: KPointer) : RelativePointerResult

  /**
   * The relative pointer ended with `#` and the resolved location is (or appears to be) an array element. The [index]
   * is the zero-based position of that element within its parent array.
   *
   * Whether a segment is treated as an array index is determined by whether its string form parses as a non-negative
   * integer — consistent with JSON Pointer addressing conventions. This determination is made without access to the
   * actual JSON document.
   *
   * @property index The zero-based array index.
   */
  @Poko public class Index(public val index: Int) : RelativePointerResult

  /**
   * The relative pointer ended with `#` and the resolved location is an object member. The [key] is the name of that
   * member within its parent object.
   *
   * @property key The object member name.
   */
  @Poko public class Key(public val key: String) : RelativePointerResult
}

/**
 * Represents a JSON Pointer as defined in RFC 6901.
 *
 * A JSON Pointer is a string that identifies a specific value within a JSON document using an array of reference
 * tokens. Segments are separated by '/' and may contain '~' (for escaping) characters.
 *
 * Relative JSON Pointers (draft-bhutton-relative-json-pointer-00) are supported via the [plus] operator, which accepts
 * a relative pointer string and returns a [RelativePointerResult]. The [minus] operator computes the relative pointer
 * string that navigates from this pointer to another.
 *
 * @property segments The internal immutable list of path segments
 */
@Suppress("detekt:LibraryEntitiesShouldNotBePublic")
@JvmInline
public value class KPointer internal constructor(private val segments: ImmutableList<String>) {
  /** Companion object for creating [KPointer] instances and providing constants. */
  public companion object {
    /** The root pointer, representing the entire JSON document. */
    public val ROOT: KPointer = KPointer(persistentListOf())

    /**
     * Creates a [KPointer] from a strict RFC 6901 JSON Pointer string.
     *
     * @param path The path string, which must be empty or start with '/'. Per RFC 6901, segments are encoded (~0 for ~,
     *   ~1 for /).
     * @return A KPointer instance representing the parsed path.
     * @throws IllegalArgumentException if the path does not start with '/' (unless empty), or if a segment contains a
     *   `~` not immediately followed by `0` or `1` (including a trailing `~`). Relative JSON Pointer strings (which
     *   start with a digit) are rejected; use [plus] instead.
     */
    public fun fromKPointer(path: String): KPointer {
      if (path.isEmpty()) return ROOT

      if (!path.startsWith("/"))
        throw PointerMissingLeadingSlash("JSON Pointers must be the empty string or start with '/'")

      return KPointer(path.substring(1).split('/').map { decodeSegment(it) }.toPersistentList())
    }

    /**
     * Convenience parser that delegates to the encoding-specific factory matching [path]'s prefix:
     *
     * - A string starting with `/` is parsed via [fromKPointer] (strict RFC 6901).
     * - A string starting with `#` is parsed via [fromFragment] (RFC 6901 §6 URI fragment).
     * - Anything else — including the empty string — is parsed via [fromDotNotation] (Mustache-style dot notation).
     *
     * If you know the encoding of [path] in advance, prefer the specific factory ([fromKPointer], [fromFragment], or
     * [fromDotNotation]) so that mis-encoded input fails with a precise message rather than being silently interpreted
     * as a different encoding.
     *
     * @param path The pointer string to parse.
     * @return A [KPointer] equivalent to the result of the delegated factory.
     * @throws IllegalArgumentException with the message from whichever delegated factory rejected the input.
     */
    public fun from(path: String): KPointer =
      when {
        path.startsWith("/") -> fromKPointer(path)
        path.startsWith("#") -> fromFragment(path)
        else -> fromDotNotation(path)
      }

    /**
     * Creates a [KPointer] from a Mustache-style dot-notation path string.
     *
     * Unlike [fromKPointer], this parser uses `.` as the segment separator and performs no escape decoding: the
     * segments of the returned pointer are exactly the substrings between dots.
     *
     * Parsing rules:
     * - An empty string, or a string consisting entirely of `.` characters (`"."`, `".."`, etc.), returns [ROOT]. Such
     *   strings carry no segment information.
     * - Otherwise, if the string starts with `.`, the leading `.` is stripped (so `".foo.bar"` parses identically to
     *   `"foo.bar"`).
     * - The remaining string is split on `.`. Each resulting substring becomes one segment verbatim.
     * - Empty segments are rejected. Trailing dots (`"foo."`), consecutive dots (`"foo..bar"`), and leading double dots
     *   followed by content (`"..foo"`) all produce empty segments and therefore throw.
     *
     * @param path The dot-notation path string.
     * @return A [KPointer] whose segments correspond to the dot-separated tokens of [path].
     * @throws IllegalArgumentException if [path] would produce an empty segment.
     */
    public fun fromDotNotation(path: String): KPointer {
      if (path.all { it == '.' }) return ROOT

      val body = if (path.startsWith(".")) path.substring(1) else path
      val parts = body.split('.')
      if (parts.any { it.isEmpty() }) throw DotEmptySegment("Dot pointer must not contain empty segments: '$path'")

      return KPointer(parts.toPersistentList())
    }

    /**
     * Creates a [KPointer] from a URI fragment identifier as defined in RFC 6901 §6.
     *
     * The fragment must start with `#`. The remainder is percent-decoded per RFC 3986, then parsed as a JSON Pointer
     * string.
     *
     * @param fragment The URI fragment string, which must start with `#`.
     * @return A [KPointer] represented by the fragment.
     * @throws IllegalArgumentException if the fragment does not start with `#`, contains invalid percent-encoding
     *   sequences, or the resulting pointer string is invalid.
     */
    public fun fromFragment(fragment: String): KPointer {
      if (!fragment.startsWith("#")) throw FragmentMissingHash("URI fragment must start with '#', got: $fragment")

      return fromKPointer(percentDecodeFragment(fragment.substring(1)))
    }
  }

  /**
   * Checks if this pointer is the root pointer.
   *
   * @return true if this pointer has no segments (representing the entire document), false otherwise.
   */
  public val isRoot: Boolean
    get() = segments.isEmpty()

  /**
   * Returns the number of path segments in this pointer.
   *
   * @return The count of segments; `0` for the root pointer.
   */
  public val depth: Int
    get() = segments.size

  /**
   * Returns the parent pointer of this pointer.
   *
   * @return The parent [KPointer], which excludes the last segment if present.
   * @throws UnsupportedOperationException if called on the root pointer, as it has no parent.
   */
  public val parent: KPointer
    get() {
      return when (val len = segments.size) {
        0 -> error("Root pointer has no parent")
        1 -> ROOT
        else -> KPointer(segments.subList(0, len - 1))
      }
    }

  /**
   * Returns the path segment at the specified index.
   *
   * @param index The zero-based index of the segment to retrieve.
   * @return The segment string at the given position.
   * @throws IndexOutOfBoundsException if the index is out of range.
   */
  public operator fun get(index: Int): String = segments[index]

  /**
   * Returns the path segment at the specified index.
   *
   * @param index The zero-based index of the segment to retrieve.
   * @return The segment string at the given position.
   * @throws IndexOutOfBoundsException if the index is out of range.
   */
  @Deprecated(
    message = "Renamed to get(index)",
    replaceWith = ReplaceWith("get(index)"),
    level = DeprecationLevel.WARNING,
  )
  public fun getSegment(index: Int): String = get(index)

  /**
   * Concatenates this pointer with another pointer, creating a new pointer with combined segments.
   *
   * @param other The [KPointer] to append to this one.
   * @return A new [KPointer] containing all segments from both pointers.
   */
  public operator fun plus(other: KPointer): KPointer = KPointer((segments + other.segments).toPersistentList())

  /**
   * Applies a Relative JSON Pointer (draft-bhutton-relative-json-pointer-00) to this pointer.
   *
   * The non-negative integer prefix determines how many levels to ascend. An optional `+N` or `-N` suffix adjusts the
   * last segment of the traversed pointer as an array index. The result depends on whether `#` is present:
   *
   * - No `#`: returns [RelativePointerResult.Pointer] with the resolved absolute pointer.
   * - `#` present, last segment is a non-negative integer string: returns [RelativePointerResult.Index].
   * - `#` present, last segment is any other string: returns [RelativePointerResult.Key].
   *
   * Note: `Index` vs `Key` is determined without document context, using integer-string detection as a proxy for array
   * vs. object membership — consistent with JSON Pointer addressing conventions.
   *
   * @param other A valid Relative JSON Pointer string.
   * @return A [RelativePointerResult] describing the resolved location or member key/index.
   * @throws IllegalArgumentException if [other] is not a valid Relative JSON Pointer string, if the prefix exceeds this
   *   pointer's [depth], if an index adjustment targets a non-integer segment or would produce a negative index, or if
   *   `#` is used when the traversed pointer is the root.
   */
  public operator fun plus(other: String): RelativePointerResult {
    val parsed = parseRelativePointer(other)
    requireOrThrow(parsed.levelsUp <= depth) {
      RelativeLevelsExceedDepth("Cannot navigate ${parsed.levelsUp} levels up from a pointer of depth $depth")
    }

    val afterTraversal = KPointer(segments.subList(0, depth - parsed.levelsUp).toPersistentList())

    val afterAdjustment =
      if (parsed.indexAdjustment != 0) {
        requireOrThrow(!afterTraversal.isRoot) {
          RelativeAdjustOnRoot("Cannot apply index adjustment to the root pointer")
        }
        val lastSeg = afterTraversal[afterTraversal.depth - 1]
        val idx =
          lastSeg.toIntOrNull()
            ?: throw RelativeAdjustNonInteger("Index adjustment requires an integer segment, got: '$lastSeg'")
        val newIdx = idx + parsed.indexAdjustment
        requireOrThrow(newIdx >= 0) {
          RelativeNegativeIndex("Index adjustment would result in negative index: $newIdx")
        }
        afterTraversal.parent + KPointer(persistentListOf(newIdx.toString()))
      } else {
        afterTraversal
      }

    if (parsed.isKey) {
      requireOrThrow(!afterAdjustment.isRoot) {
        RelativeHashOnRoot("Cannot use '#' suffix when resolved pointer is root")
      }
      val lastSeg = afterAdjustment[afterAdjustment.depth - 1]
      return lastSeg.toIntOrNull()?.takeIf { it >= 0 }?.let { RelativePointerResult.Index(it) }
        ?: RelativePointerResult.Key(lastSeg)
    }

    return RelativePointerResult.Pointer(afterAdjustment + parsed.suffix)
  }

  /**
   * Returns the Relative JSON Pointer string that navigates from this pointer to [other].
   *
   * The result is the minimal "go-up-N-levels, then descend" form and never uses index adjustments. The returned string
   * `rel` satisfies the invariant: `(this + rel) == RelativePointerResult.Pointer(other)`.
   *
   * @param other The target [KPointer].
   * @return A Relative JSON Pointer string (draft-bhutton-relative-json-pointer-00).
   */
  public operator fun minus(other: KPointer): String {
    var commonLength = 0
    val minDepth = minOf(depth, other.depth)
    while (commonLength < minDepth && segments[commonLength] == other.segments[commonLength]) {
      commonLength++
    }

    val levelsUp = depth - commonLength
    val remaining = other.segments.drop(commonLength)

    return if (remaining.isEmpty()) {
      "$levelsUp"
    } else {
      "$levelsUp/" + remaining.joinToString("/") { encodeSegment(it) }
    }
  }

  /**
   * Returns the string representation of this pointer.
   *
   * @return The RFC 6901 compliant path string, with segments separated by '/' and properly encoded. Returns empty
   *   string for the root pointer.
   */
  public override fun toString(): String =
    if (segments.isEmpty()) {
      EMPTY
    } else {
      "/" + segments.joinToString(separator = "/") { encodeSegment(it) }
    }

  /**
   * Returns the URI fragment identifier representation of this pointer, as defined in RFC 6901 §6.
   *
   * The result starts with `#`, followed by the percent-encoded pointer string. Characters that are not allowed
   * unencoded in a URI fragment (RFC 3986 §3.5) are encoded as `%XX` using uppercase hex and UTF-8 byte values.
   *
   * @return The URI fragment string for this pointer.
   */
  public fun toFragment(): String = "#" + percentEncodeFragment(toString())

  /**
   * Returns the dot-notation string representation of this pointer.
   *
   * This is the inverse of [Companion.fromDotNotation]. Segments are joined with `.` and emitted verbatim — no escape
   * encoding is performed. Unlike [toString], the result does not start with a separator.
   *
   * The root pointer is emitted as `"."` (not the empty string), so that the round-trip
   * `fromDotNotation(p.toDotNotation()) == p` holds for every pointer, including [ROOT].
   *
   * Because dot notation has no escape mechanism, a segment that contains a literal `.` cannot be round-tripped through
   * [Companion.fromDotNotation]. This function therefore throws rather than emit a lossy string.
   *
   * @return The dot-notation path string; `"."` for the root pointer.
   * @throws IllegalArgumentException if any segment contains a `.` character.
   */
  public fun toDotNotation(): String {
    if (isRoot) return "."

    require(segments.none { '.' in it }) { "Cannot represent JSON Pointer as dot notation: a segment contains '.'" }

    return segments.joinToString(separator = ".")
  }

  /**
   * Pops the first segment from this pointer, returning both the segment and a new pointer without that segment.
   *
   * @return A [Pair] where the first element is the popped segment string and the second element is a new [KPointer]
   *   with the remaining segments.
   * @throws UnsupportedOperationException if called on the root pointer
   */
  public fun pop(): Pair<String, KPointer> =
    when {
      segments.isEmpty() -> error("cannot pop from the root KPointer")
      segments.size == 1 -> segments.first() to ROOT
      else -> segments.first() to KPointer(segments.drop(1).toPersistentList())
    }
}

private fun encodeSegment(segment: String) =
  segment
    .toList()
    .map {
      when (it) {
        '~' -> "~0"
        '/' -> "~1"
        else -> it
      }
    }
    .joinToString(separator = "")

private fun decodeSegment(segment: String): String {
  val decoded = StringBuilder(segment.length)
  var i = 0

  while (i < segment.length) {
    val c = segment[i]

    if (c == '~') {
      when (segment.getOrNull(i + 1)) {
        '0' -> decoded.append('~')
        '1' -> decoded.append('/')
        else -> throw PointerInvalidTildeEscape("'~' must be followed by '0' or '1' in segment '$segment', at index $i")
      }
      i += 2
    } else {
      decoded.append(c)
      i++
    }
  }

  return decoded.toString()
}

private data class ParsedRelativePointer(
  val levelsUp: Int,
  val indexAdjustment: Int,
  val suffix: KPointer,
  val isKey: Boolean,
)

private val Char.isAsciiDigit: Boolean
  get() = this in '0'..'9'

private fun parseRelativePointerPrefix(rel: String): Pair<Int, Int> {
  var i = 0
  while (i < rel.length && rel[i].isAsciiDigit) i++
  val levelStr = rel.substring(0, i)

  if (levelStr.length > 1) {
    if (levelStr[0] == '0')
      throw RelativeMalformedSyntax("Relative JSON Pointer prefix must not have leading zeros: '$rel'")
  }
  val levelsUp =
    levelStr.toIntOrNull() ?: throw IllegalArgumentException("Relative JSON Pointer prefix is too large: '$rel'")

  return levelsUp to i
}

private fun parseRelativePointerSuffix(rel: String, startIdx: Int): Pair<Int, Int> {
  var i = startIdx
  var indexAdj = 0

  if (rel[i] == '+' || rel[i] == '-') {
    val sign = if (rel[i] == '+') 1 else -1
    i++
    requireOrThrow(i < rel.length && rel[i].isAsciiDigit) {
      RelativeMalformedSyntax("Expected digits after index adjustment sign in relative pointer: '$rel'")
    }
    val adjStart = i
    while (i < rel.length && rel[i].isAsciiDigit) i++
    val adjStr = rel.substring(adjStart, i)

    if (adjStr.length > 1) {
      requireOrThrow(adjStr[0] != '0') {
        RelativeMalformedSyntax("Index adjustment must not have leading zeros: '$rel'")
      }
    }
    indexAdj =
      sign * (adjStr.toIntOrNull() ?: throw IllegalArgumentException("Index adjustment value is too large: '$rel'"))
  }

  return indexAdj to i
}

private fun parseRelativePointer(rel: String): ParsedRelativePointer {
  requireOrThrow(rel.isNotEmpty()) { RelativeMalformedSyntax("Relative JSON Pointer must not be empty") }
  requireOrThrow(rel[0].isAsciiDigit) {
    RelativeMalformedSyntax("Relative JSON Pointer must start with a non-negative integer, got: '$rel'")
  }

  val (levelsUp, i) = parseRelativePointerPrefix(rel)

  return when {
    i >= rel.length -> ParsedRelativePointer(levelsUp, 0, KPointer.ROOT, false)
    rel[i] == '#' -> {
      requireOrThrow(i == rel.length - 1) {
        RelativeMalformedSyntax("Unexpected characters after '#' in relative pointer: '$rel'")
      }
      ParsedRelativePointer(levelsUp, 0, KPointer.ROOT, true)
    }
    else -> {
      val (indexAdj, nextI) = parseRelativePointerSuffix(rel, i)
      when {
        nextI >= rel.length -> ParsedRelativePointer(levelsUp, indexAdj, KPointer.ROOT, false)
        rel[nextI] == '#' -> {
          requireOrThrow(nextI == rel.length - 1) {
            RelativeMalformedSyntax("Unexpected characters after '#' in relative pointer: '$rel'")
          }
          ParsedRelativePointer(levelsUp, indexAdj, KPointer.ROOT, true)
        }
        rel[nextI] == '/' -> {
          val suffix = KPointer.from(rel.substring(nextI))
          ParsedRelativePointer(levelsUp, indexAdj, suffix, false)
        }
        else ->
          throw RelativeMalformedSyntax(
            "Expected '/', '#', or end of string in relative pointer at position $nextI: '$rel'"
          )
      }
    }
  }
}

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

internal inline fun requireOrThrow(condition: Boolean, exception: () -> IllegalArgumentException) {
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
     * - Anything else — including the empty string — is parsed via [fromJsPath] (JavaScript access path notation).
     *
     * If you know the encoding of [path] in advance, prefer the specific factory ([fromKPointer], [fromFragment], or
     * [fromJsPath]) so that mis-encoded input fails with a precise message rather than being silently interpreted as a
     * different encoding.
     *
     * @param path The pointer string to parse.
     * @return A [KPointer] equivalent to the result of the delegated factory.
     * @throws IllegalArgumentException with the message from whichever delegated factory rejected the input.
     */
    public fun from(path: String): KPointer =
      when {
        path.startsWith("/") -> fromKPointer(path)
        path.startsWith("#") -> fromFragment(path)
        else -> fromJsPath(path)
      }

    /**
     * Creates a [KPointer] from a JavaScript access path string: the static member-access subset of JavaScript syntax
     * used by APIs such as Vega-Lite's `encoding.*.field` (dot segments, quoted-bracket segments, and numeric-bracket
     * segments, with backslash escaping).
     *
     * Parsing rules:
     * - An empty string returns [ROOT].
     * - Segments are separated by `.` or by `[...]` brackets; a bracket may immediately follow a dot segment or another
     *   bracket (`foo[0]['bar']`).
     * - A bracket contains either a run of digits (`[0]`) or a single- or double-quoted string (`['a']`, `["a"]`),
     *   whose contents become the segment verbatim; `\` inside a quoted bracket escapes the active quote character or a
     *   literal `\`.
     * - Inside a dot segment, `\` escapes a literal `.`, `[`, `]`, or `\` into the segment.
     * - Empty segments are rejected: a leading `.`, a trailing `.`, and consecutive dots all produce one.
     *
     * @param path The JavaScript access path string.
     * @return A [KPointer] whose segments correspond to the parsed access path.
     * @throws IllegalArgumentException if [path] is syntactically malformed: an unterminated bracket or quote, an empty
     *   bracket, a dangling backslash, junk after a closing quote, or an empty segment.
     */
    public fun fromJsPath(path: String): KPointer {
      if (path.isEmpty()) return ROOT

      return KPointer(JsPathScanner(path).parse().toPersistentList())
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
   * @throws IllegalStateException if called on the root pointer, as it has no parent.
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
   * kPointer represents array indices as [Int]. A prefix larger than [Int.MAX_VALUE] always exceeds this pointer's
   * [depth] and fails as such. An index segment, or an adjusted index, larger than [Int.MAX_VALUE] is not an index
   * kPointer can represent: an index adjustment on it fails with [RelativeAdjustNonInteger], and `#` on it yields a
   * [RelativePointerResult.Key].
   *
   * @param other A valid Relative JSON Pointer string.
   * @return A [RelativePointerResult] describing the resolved location or member key/index.
   * @throws KPointerException if [other] is not a valid Relative JSON Pointer string ([RelativeMalformedSyntax]); if
   *   the prefix exceeds this pointer's [depth] ([RelativeLevelsExceedDepth]); if an index adjustment is applied at the
   *   root ([RelativeAdjustOnRoot]); if an index adjustment targets a segment that is not an integer kPointer can
   *   represent, or would produce an index above [Int.MAX_VALUE] ([RelativeAdjustNonInteger]); if an index adjustment
   *   would produce a negative index ([RelativeNegativeIndex]); or if `#` is used when the traversed pointer is the
   *   root ([RelativeHashOnRoot]).
   */
  public operator fun plus(other: String): RelativePointerResult {
    val parsed = parseRelativePointer(other)
    // A prefix too large for an Int necessarily exceeds this pointer's depth, which is itself an Int.
    val levelsUp =
      parsed.levelsUpDigits.toIntOrNull()?.takeIf { it <= depth }
        ?: throw RelativeLevelsExceedDepth(
          "Cannot navigate ${parsed.levelsUpDigits} levels up from a pointer of depth $depth"
        )
    val afterTraversal = KPointer(segments.subList(0, depth - levelsUp).toPersistentList())
    val adjustment = parsed.indexAdjustment

    val afterAdjustment =
      if (adjustment != null) {
        requireOrThrow(!afterTraversal.isRoot) {
          RelativeAdjustOnRoot("Cannot apply index adjustment to the root pointer")
        }

        val lastSeg = afterTraversal[afterTraversal.depth - 1]

        afterTraversal.parent + KPointer(persistentListOf(adjustIndex(lastSeg, adjustment).toString()))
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
   * Returns the JavaScript access path string representation of this pointer.
   *
   * This is the inverse of [Companion.fromJsPath]. The canonical form is dot-preferred: a numeric segment is emitted in
   * bracket form (`[0]`); a segment that is a safe dot identifier (non-empty, containing none of `.`, `[`, `]`, `'`,
   * `"`, or `\`) is emitted in dot form (`.key`, with no leading dot on the first segment); any other segment is
   * emitted bracket-quoted (`['…']`) with `'` and `\` backslash-escaped, preferred over dot-form escaping for
   * readability. The empty string is not a safe dot identifier, so an empty segment is also bracket-quoted (`['']`).
   *
   * This function is lossless for every segment and therefore never throws. The root pointer is emitted as `""`, so
   * that the round-trip `fromJsPath(p.toJsPath()) == p` holds for every pointer, including [ROOT].
   *
   * @return The JavaScript access path string; `""` for the root pointer.
   */
  public fun toJsPath(): String {
    if (isRoot) return EMPTY

    return buildString {
      segments.forEachIndexed { index, segment ->
        when {
          segment.isNotEmpty() && segment.all { it.isAsciiDigit } -> append('[').append(segment).append(']')
          segment.isSafeJsPathDotIdentifier() -> {
            if (index > 0) append('.')
            append(segment)
          }
          else -> append("['").append(segment.escapeForJsPathQuotedBracket()).append("']")
        }
      }
    }
  }

  /**
   * Pops the first segment from this pointer, returning both the segment and a new pointer without that segment.
   *
   * @return A [Pair] where the first element is the popped segment string and the second element is a new [KPointer]
   *   with the remaining segments.
   * @throws IllegalStateException if called on the root pointer, as it has no segment to pop.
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

/**
 * A syntactically valid Relative JSON Pointer, split into its parts.
 *
 * The prefix is kept as its digit string, not an [Int], because the grammar puts no upper bound on it; whether it is
 * usable depends on the base pointer's depth, which is only known when the pointer is applied.
 *
 * @property levelsUpDigits The non-negative integer prefix, as written (no leading zeros).
 * @property indexAdjustment The `+N`/`-N` index adjustment, or `null` if there is none or it is zero.
 * @property suffix The pointer to descend into after traversal; [KPointer.ROOT] if there is none.
 * @property isKey Whether the pointer ends in `#`.
 */
private data class ParsedRelativePointer(
  val levelsUpDigits: String,
  val indexAdjustment: IndexAdjustment?,
  val suffix: KPointer,
  val isKey: Boolean,
)

/**
 * A non-zero `+N`/`-N` index adjustment from a Relative JSON Pointer.
 *
 * The magnitude is kept as its digit string because the grammar puts no upper bound on it.
 *
 * @property isNegative Whether the adjustment is `-N` rather than `+N`.
 * @property digits The magnitude `N`, as written (no leading zeros).
 */
private data class IndexAdjustment(val isNegative: Boolean, val digits: String) {
  override fun toString(): String = (if (isNegative) "-" else "+") + digits
}

internal val Char.isAsciiDigit: Boolean
  get() = this in '0'..'9'

/**
 * Applies [adjustment] to the array index in [segment] and returns the adjusted index.
 *
 * The arithmetic is done in [Long], so it cannot overflow. kPointer represents indices as [Int], so a [segment] or an
 * adjusted index larger than [Int.MAX_VALUE] is not an index kPointer can represent. An adjustment whose magnitude
 * exceeds [Int.MAX_VALUE] takes any [Int] index below zero when it is `-N`, or above [Int.MAX_VALUE] when it is `+N`,
 * so it saturates to the matching [Long] bound and fails the corresponding range check.
 *
 * @param segment The last segment of the traversed pointer, expected to hold an array index.
 * @param adjustment The index adjustment to apply.
 * @return The adjusted index.
 * @throws RelativeAdjustNonInteger if [segment] is not an [Int], or the adjusted index exceeds [Int.MAX_VALUE].
 * @throws RelativeNegativeIndex if the adjusted index is negative.
 */
private fun adjustIndex(segment: String, adjustment: IndexAdjustment): Int {
  val index =
    segment.toIntOrNull()
      ?: throw RelativeAdjustNonInteger(
        "Index adjustment requires an integer segment no larger than ${Int.MAX_VALUE}, got: '$segment'"
      )
  val magnitude = adjustment.digits.toIntOrNull()?.toLong()
  val adjusted =
    when {
      magnitude == null -> if (adjustment.isNegative) Long.MIN_VALUE else Long.MAX_VALUE
      adjustment.isNegative -> index - magnitude
      else -> index + magnitude
    }

  requireOrThrow(adjusted >= 0) {
    RelativeNegativeIndex("Index adjustment would result in a negative index: $segment$adjustment")
  }
  requireOrThrow(adjusted <= Int.MAX_VALUE) {
    RelativeAdjustNonInteger(
      "Index adjustment would exceed the largest supported index (${Int.MAX_VALUE}): $segment$adjustment"
    )
  }

  return adjusted.toInt()
}

private fun parseRelativePointerPrefix(rel: String): Pair<String, Int> {
  var i = 0
  while (i < rel.length && rel[i].isAsciiDigit) i++
  val levelStr = rel.substring(0, i)

  if (levelStr.length > 1) {
    if (levelStr[0] == '0')
      throw RelativeMalformedSyntax("Relative JSON Pointer prefix must not have leading zeros: '$rel'")
  }

  return levelStr to i
}

private fun parseRelativePointerSuffix(rel: String, startIdx: Int): Pair<IndexAdjustment?, Int> {
  var i = startIdx
  var adjustment: IndexAdjustment? = null

  if (rel[i] == '+' || rel[i] == '-') {
    val isNegative = rel[i] == '-'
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

    // A zero adjustment (`+0`/`-0`) is a no-op, exactly like no adjustment at all.
    if (adjStr != "0") adjustment = IndexAdjustment(isNegative, adjStr)
  }

  return adjustment to i
}

private fun parseRelativePointer(rel: String): ParsedRelativePointer {
  requireOrThrow(rel.isNotEmpty()) { RelativeMalformedSyntax("Relative JSON Pointer must not be empty") }
  requireOrThrow(rel[0].isAsciiDigit) {
    RelativeMalformedSyntax("Relative JSON Pointer must start with a non-negative integer, got: '$rel'")
  }

  val (levelsUpDigits, i) = parseRelativePointerPrefix(rel)

  return when {
    i >= rel.length -> ParsedRelativePointer(levelsUpDigits, null, KPointer.ROOT, false)
    rel[i] == '#' -> {
      requireOrThrow(i == rel.length - 1) {
        RelativeMalformedSyntax("Unexpected characters after '#' in relative pointer: '$rel'")
      }
      ParsedRelativePointer(levelsUpDigits, null, KPointer.ROOT, true)
    }
    else -> {
      val (indexAdj, nextI) = parseRelativePointerSuffix(rel, i)
      when {
        nextI >= rel.length -> ParsedRelativePointer(levelsUpDigits, indexAdj, KPointer.ROOT, false)
        rel[nextI] == '#' -> {
          requireOrThrow(nextI == rel.length - 1) {
            RelativeMalformedSyntax("Unexpected characters after '#' in relative pointer: '$rel'")
          }
          ParsedRelativePointer(levelsUpDigits, indexAdj, KPointer.ROOT, true)
        }
        rel[nextI] == '/' -> {
          val suffix = KPointer.from(rel.substring(nextI))
          ParsedRelativePointer(levelsUpDigits, indexAdj, suffix, false)
        }
        else ->
          throw RelativeMalformedSyntax(
            "Expected '/', '#', or end of string in relative pointer at position $nextI: '$rel'"
          )
      }
    }
  }
}

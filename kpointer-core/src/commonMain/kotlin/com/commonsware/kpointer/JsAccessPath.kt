/*
 Copyright 2026 Mark L. Murphy

 Licensed under the Apache License, Version 2.0 (the "License");
 you may not use this file except in compliance with the License.
 You may obtain a copy of the License at

     http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
*/

package com.commonsware.kpointer

private const val JS_PATH_DOT_IDENTIFIER_UNSAFE_CHARS = ".[]'\"\\"

/**
 * True if this segment can be emitted in [KPointer.toJsPath]'s dot form (`.key`) without ambiguity: non-empty and free
 * of every character the JavaScript access path grammar treats specially.
 */
internal fun String.isSafeJsPathDotIdentifier(): Boolean =
  isNotEmpty() && none { it in JS_PATH_DOT_IDENTIFIER_UNSAFE_CHARS }

/** Escapes `\` and `'` so this segment can be embedded in a [KPointer.toJsPath] single-quoted bracket. */
internal fun String.escapeForJsPathQuotedBracket(): String = buildString {
  for (c in this@escapeForJsPathQuotedBracket) {
    if (c == '\\' || c == '\'') append('\\')
    append(c)
  }
}

/**
 * Single-pass scanner for JavaScript access path notation (see [KPointer.Companion.fromJsPath]). The grammar is flat
 * and non-recursive — a lexing problem, not a parsing one — so a hand-rolled cursor over [path] is sufficient. A
 * bracket is allowed to open the very first segment (not just follow a dot segment or another bracket), so that every
 * pointer produced by [KPointer.toJsPath] — including one whose first segment is numeric or otherwise bracket-quoted —
 * round-trips back through this scanner.
 */
internal class JsPathScanner(private val path: String) {
  private var index = 0

  fun parse(): List<String> {
    val segments = mutableListOf<String>()

    if (path[0] == '[') {
      index = 1
      segments.add(scanBracket())
    } else {
      val first = scanDotSegment()

      requireOrThrow(first.isNotEmpty()) {
        JsAccessPathMalformed("JavaScript access path must not contain an empty segment: '$path'")
      }
      segments.add(first)
    }

    while (index < path.length) {
      when (path[index]) {
        '.' -> {
          index++
          val next = scanDotSegment()

          requireOrThrow(next.isNotEmpty()) {
            JsAccessPathMalformed("JavaScript access path must not contain an empty segment: '$path'")
          }
          segments.add(next)
        }
        '[' -> {
          index++
          segments.add(scanBracket())
        }
        else -> throw JsAccessPathMalformed("Unexpected character in JavaScript access path at index $index: '$path'")
      }
    }

    return segments
  }

  private fun scanDotSegment(): String {
    val sb = StringBuilder()

    while (index < path.length) {
      val c = path[index]

      when {
        c == '.' || c == '[' -> return sb.toString()
        c == '\\' -> {
          index++
          requireOrThrow(index < path.length) {
            JsAccessPathMalformed("Dangling backslash escape in JavaScript access path: '$path'")
          }
          sb.append(path[index])
          index++
        }
        else -> {
          sb.append(c)
          index++
        }
      }
    }

    return sb.toString()
  }

  private fun scanBracket(): String {
    requireOrThrow(index < path.length) {
      JsAccessPathMalformed("Unterminated bracket in JavaScript access path: '$path'")
    }

    val c = path[index]

    return when {
      c == '\'' || c == '"' -> scanQuotedBracket(c)
      c.isAsciiDigit -> scanNumericBracket()
      else ->
        throw JsAccessPathMalformed("Malformed bracket content in JavaScript access path at index $index: '$path'")
    }
  }

  private fun scanNumericBracket(): String {
    val start = index

    while (index < path.length && path[index].isAsciiDigit) index++
    requireOrThrow(index < path.length && path[index] == ']') {
      JsAccessPathMalformed("Unterminated or malformed numeric bracket in JavaScript access path: '$path'")
    }

    val digits = path.substring(start, index)

    index++

    return digits
  }

  private fun scanQuotedBracket(quote: Char): String {
    index++
    val sb = StringBuilder()
    var closed = false

    while (!closed) {
      requireOrThrow(index < path.length) {
        JsAccessPathMalformed("Unterminated quote in JavaScript access path: '$path'")
      }
      val c = path[index]

      when {
        c == quote -> {
          index++
          closed = true
        }
        c == '\\' -> {
          index++
          requireOrThrow(index < path.length) {
            JsAccessPathMalformed("Dangling backslash escape in JavaScript access path: '$path'")
          }
          sb.append(path[index])
          index++
        }
        else -> {
          sb.append(c)
          index++
        }
      }
    }

    requireOrThrow(index < path.length && path[index] == ']') {
      JsAccessPathMalformed("Expected ']' after quoted bracket in JavaScript access path: '$path'")
    }
    index++

    return sb.toString()
  }
}

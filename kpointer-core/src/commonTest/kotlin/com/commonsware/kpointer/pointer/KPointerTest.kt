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

package com.commonsware.kpointer.pointer

import com.commonsware.kpointer.KPointer
import com.commonsware.kpointer.RelativePointerResult
import de.infix.testBalloon.framework.core.testSuite
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe

val KPointerTestSuite by testSuite {
  testSuite("root") {
    test("isRoot true") { KPointer.ROOT.isRoot shouldBe true }
    test("depth") { KPointer.ROOT.depth shouldBe 0 }
    test("has no parent") { shouldThrow<IllegalStateException> { KPointer.ROOT.parent } }
    test("string representation empty") { KPointer.ROOT.toString() shouldBe "" }
    test("has no segments") { shouldThrow<IndexOutOfBoundsException> { KPointer.ROOT[0] } }
    test("created from empty string") { KPointer.from("") shouldBe KPointer.ROOT }
    test("pop should fail") { shouldThrow<IllegalStateException> { KPointer.ROOT.pop() } }
  }

  testSuite("/foo") {
    val underTest = KPointer.from("/foo")

    test("isRoot false") { underTest.isRoot shouldBe false }
    test("parent is root") { underTest.parent shouldBe KPointer.ROOT }
    test("depth") { underTest.depth shouldBe 1 }
    test("toString()") { underTest.toString() shouldBe "/foo" }
    test("equality") { underTest shouldBe KPointer.from("/foo") }
    test("first segment") { underTest[0] shouldBe "foo" }
    test("has 1 segments") { shouldThrow<IndexOutOfBoundsException> { underTest[1] } }

    @Suppress("DEPRECATION") test("getSegment delegates to get") { underTest.getSegment(0) shouldBe underTest[0] }

    test("pop") {
      val (base, sub) = underTest.pop()

      base shouldBe "foo"
      sub shouldBe KPointer.ROOT
    }
  }

  testSuite("/foo/bar") {
    val underTest = KPointer.from("/foo/bar")

    test("isRoot false") { underTest.isRoot shouldBe false }
    test("parent is foo") { underTest.parent shouldBe KPointer.from("/foo") }
    test("depth") { underTest.depth shouldBe 2 }
    test("toString()") { underTest.toString() shouldBe "/foo/bar" }
    test("equality") { underTest shouldBe KPointer.from("/foo/bar") }
    test("concatenation") { underTest shouldBe KPointer.from("/foo") + KPointer.from("/bar") }
    test("first segment") { underTest[0] shouldBe "foo" }
    test("second segment") { underTest[1] shouldBe "bar" }
    test("has 2 segments") { shouldThrow<IndexOutOfBoundsException> { underTest[2] } }

    test("pop") {
      val (base, sub) = underTest.pop()

      base shouldBe "foo"
      sub shouldBe KPointer.from("/bar")
    }
  }

  testSuite("/0/bar") {
    val underTest = KPointer.from("/0/bar")

    test("isRoot false") { underTest.isRoot shouldBe false }
    test("parent is 0") { underTest.parent shouldBe KPointer.from("/0") }
    test("depth") { underTest.depth shouldBe 2 }
    test("toString()") { underTest.toString() shouldBe "/0/bar" }
    test("equality") { underTest shouldBe KPointer.from("/0/bar") }
    test("concatenation") { underTest shouldBe KPointer.from("/0") + KPointer.from("/bar") }
    test("first segment") { underTest[0] shouldBe "0" }
    test("second segment") { underTest[1] shouldBe "bar" }
    test("has 2 segments") { shouldThrow<IndexOutOfBoundsException> { underTest[2] } }

    test("pop") {
      val (base, sub) = underTest.pop()

      base shouldBe "0"
      sub shouldBe KPointer.from("/bar")
    }
  }

  testSuite("/foo/0") {
    val underTest = KPointer.from("/foo/0")

    test("isRoot false") { underTest.isRoot shouldBe false }
    test("parent is foo") { underTest.parent shouldBe KPointer.from("/foo") }
    test("depth") { underTest.depth shouldBe 2 }
    test("toString()") { underTest.toString() shouldBe "/foo/0" }
    test("equality") { underTest shouldBe KPointer.from("/foo/0") }
    test("concatenation") { underTest shouldBe KPointer.from("/foo") + KPointer.from("/0") }
    test("first segment") { underTest[0] shouldBe "foo" }
    test("second segment") { underTest[1] shouldBe "0" }
    test("has 2 segments") { shouldThrow<IndexOutOfBoundsException> { underTest[2] } }

    test("pop") {
      val (base, sub) = underTest.pop()

      base shouldBe "foo"
      sub shouldBe KPointer.from("/0")
    }
  }

  testSuite("dispatcher accepts dot notation") {
    test("segment without leading slash is valid dot notation") {
      KPointer.from("foo") shouldBe KPointer.fromDotNotation("foo")
    }
  }

  testSuite("tilde parsing") {
    test("~0 input") { KPointer.from("/m~0n")[0] shouldBe "m~n" }
    test("~0 output") { KPointer.from("/m~0n").toString() shouldBe "/m~0n" }
    test("~1 input") { KPointer.from("/a~1b")[0] shouldBe "a/b" }
    test("~1 output") { KPointer.from("/a~1b").toString() shouldBe "/a~1b" }
  }

  testSuite("toString() when boxed as Any") {
    test("root") {
      val boxed: Any = KPointer.ROOT

      boxed.toString() shouldBe ""
    }

    test("single segment") {
      val boxed: Any = KPointer.from("/foo")

      boxed.toString() shouldBe "/foo"
    }
  }

  testSuite("fromFragment") {
    test("root fragment") { KPointer.fromFragment("#") shouldBe KPointer.ROOT }
    test("/foo") { KPointer.fromFragment("#/foo") shouldBe KPointer.from("/foo") }
    test("/foo/bar") { KPointer.fromFragment("#/foo/bar") shouldBe KPointer.from("/foo/bar") }
    test("slash only") { KPointer.fromFragment("#/") shouldBe KPointer.from("/") }
    test("tilde-encoded segment") { KPointer.fromFragment("#/a~1b") shouldBe KPointer.from("/a~1b") }
    test("percent-encoded percent") {
      // #/c%25d decodes to /c%d which is a pointer with segment "c%d"
      KPointer.fromFragment("#/c%25d")[0] shouldBe "c%d"
    }
    test("percent-encoded caret") { KPointer.fromFragment("#/e%5Ef")[0] shouldBe "e^f" }
    test("percent-encoded pipe") { KPointer.fromFragment("#/g%7Ch")[0] shouldBe "g|h" }
    test("percent-encoded backslash") { KPointer.fromFragment("#/i%5Cj")[0] shouldBe "i\\j" }
    test("percent-encoded quote") { KPointer.fromFragment("#/k%22l")[0] shouldBe "k\"l" }
    test("percent-encoded space") { KPointer.fromFragment("#/%20")[0] shouldBe " " }
    test("tilde-zero segment") { KPointer.fromFragment("#/m~0n") shouldBe KPointer.from("/m~0n") }
    test("missing hash throws") { shouldThrow<IllegalArgumentException> { KPointer.fromFragment("/foo") } }
    test("invalid percent-encoding throws") { shouldThrow<IllegalArgumentException> { KPointer.fromFragment("#/%ZZ") } }
    test("low-nibble invalid percent-encoding throws") {
      shouldThrow<IllegalArgumentException> { KPointer.fromFragment("#/%0G") }
    }
    test("truncated percent-encoding throws") {
      shouldThrow<IllegalArgumentException> { KPointer.fromFragment("#/%2") }
    }
  }

  testSuite("toFragment") {
    test("root") { KPointer.ROOT.toFragment() shouldBe "#" }
    test("/foo") { KPointer.from("/foo").toFragment() shouldBe "#/foo" }
    test("/foo/bar") { KPointer.from("/foo/bar").toFragment() shouldBe "#/foo/bar" }
    test("slash only") { KPointer.from("/").toFragment() shouldBe "#/" }
    test("tilde-encoded segment") { KPointer.from("/a~1b").toFragment() shouldBe "#/a~1b" }
    test("segment with percent") {
      // Segment "c%d" -> pointer string "/c%d" -> fragment "#/c%25d"
      KPointer.from("/c%d").toFragment() shouldBe "#/c%25d"
    }
    test("segment with caret") { KPointer.from("/e^f").toFragment() shouldBe "#/e%5Ef" }
    test("segment with pipe") { KPointer.from("/g|h").toFragment() shouldBe "#/g%7Ch" }
    test("segment with backslash") { KPointer.from("/i\\j").toFragment() shouldBe "#/i%5Cj" }
    test("segment with quote") { KPointer.from("/k\"l").toFragment() shouldBe "#/k%22l" }
    test("segment with space") { KPointer.from("/ ").toFragment() shouldBe "#/%20" }
    test("tilde-zero segment") { KPointer.from("/m~0n").toFragment() shouldBe "#/m~0n" }
    test("roundtrip from") {
      val pointer = KPointer.from("/foo/bar")
      KPointer.fromFragment(pointer.toFragment()) shouldBe pointer
    }
    test("roundtrip special chars") {
      val pointer = KPointer.from("/c%d")
      KPointer.fromFragment(pointer.toFragment()) shouldBe pointer
    }
  }

  testSuite("dispatcher accepts relative-pointer-like strings as dot notation") {
    test("plain integer is a valid segment") { KPointer.from("0") shouldBe KPointer.fromDotNotation("0") }

    test("integer with slash is a single segment (slash not special in dot notation)") {
      KPointer.from("1/foo") shouldBe KPointer.fromDotNotation("1/foo")
    }

    test("hash character is part of segment") { KPointer.from("0#") shouldBe KPointer.fromDotNotation("0#") }

    test("plus character is part of segment") { KPointer.from("0+1") shouldBe KPointer.fromDotNotation("0+1") }

    test("multi-digit integer with slash is a single segment") {
      KPointer.from("12/foo") shouldBe KPointer.fromDotNotation("12/foo")
    }
  }

  testSuite("fromFragment() rejects Relative JSON Pointers") {
    test("plain integer prefix") { shouldThrow<IllegalArgumentException> { KPointer.fromFragment("#0") } }
    test("integer with JSON Pointer suffix") {
      shouldThrow<IllegalArgumentException> { KPointer.fromFragment("#1/foo") }
    }
    test("hash form") { shouldThrow<IllegalArgumentException> { KPointer.fromFragment("#0#") } }
  }

  testSuite("plus(String) - Pointer results") {
    // Base /foo/1 examples from the draft spec
    test("0 stays at same pointer") {
      KPointer.from("/foo/1") + "0" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo/1"))
    }
    test("1 goes up one level") {
      KPointer.from("/foo/1") + "1" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo"))
    }
    test("2 reaches root") { KPointer.from("/foo/1") + "2" shouldBe RelativePointerResult.Pointer(KPointer.ROOT) }
    test("1/0 goes up then descends") {
      KPointer.from("/foo/1") + "1/0" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo/0"))
    }
    test("2/bar navigates across subtrees") {
      KPointer.from("/foo/1") + "2/bar" shouldBe RelativePointerResult.Pointer(KPointer.from("/bar"))
    }
    test("0 on root stays at root") { KPointer.ROOT + "0" shouldBe RelativePointerResult.Pointer(KPointer.ROOT) }
    test("0/foo on root descends") {
      KPointer.ROOT + "0/foo" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo"))
    }
    test("multi-level path suffix") {
      KPointer.from("/a/b") + "1/x/y" shouldBe RelativePointerResult.Pointer(KPointer.from("/a/x/y"))
    }
    test("large prefix reaches root then descends") {
      KPointer.from("/a/b") + "2/c/d" shouldBe RelativePointerResult.Pointer(KPointer.from("/c/d"))
    }
  }

  testSuite("plus(String) - Index results") {
    test("0# on integer segment returns Index") {
      KPointer.from("/foo/3") + "0#" shouldBe RelativePointerResult.Index(3)
    }
    test("0# on zero returns Index(0)") { KPointer.from("/items/0") + "0#" shouldBe RelativePointerResult.Index(0) }
    test("0# on large index") { KPointer.from("/items/42") + "0#" shouldBe RelativePointerResult.Index(42) }
    test("1# navigates up to integer segment") {
      KPointer.from("/items/2/name") + "1#" shouldBe RelativePointerResult.Index(2)
    }
  }

  testSuite("plus(String) - Key results") {
    test("0# on non-integer segment returns Key") {
      KPointer.from("/foo/bar") + "0#" shouldBe RelativePointerResult.Key("bar")
    }
    test("1# navigates up to non-integer segment") {
      KPointer.from("/foo/3") + "1#" shouldBe RelativePointerResult.Key("foo")
    }
    test("0# on escaped segment") { KPointer.from("/a~1b/val") + "1#" shouldBe RelativePointerResult.Key("a/b") }
  }

  testSuite("plus(String) - index adjustment") {
    test("0+1 increments array index") {
      KPointer.from("/foo/1") + "0+1" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo/2"))
    }
    test("0-1 decrements array index") {
      KPointer.from("/foo/2") + "0-1" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo/1"))
    }
    test("0+0 leaves index unchanged") {
      KPointer.from("/foo/5") + "0+0" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo/5"))
    }
    test("0+3 adds to index") {
      KPointer.from("/foo/0") + "0+3" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo/3"))
    }
    test("index adjustment combined with suffix") {
      KPointer.from("/foo/1") + "0+1/bar" shouldBe RelativePointerResult.Pointer(KPointer.from("/foo/2/bar"))
    }
    test("index adjustment combined with hash - Index result") {
      KPointer.from("/foo/1") + "0+1#" shouldBe RelativePointerResult.Index(2)
    }
    test("1+1 traverses up then adjusts") {
      KPointer.from("/a/1/b") + "1+1" shouldBe RelativePointerResult.Pointer(KPointer.from("/a/2"))
    }
  }

  testSuite("plus(String) - error cases") {
    test("prefix exceeds depth throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo") + "2" } }
    test("prefix exceeds root depth throws") { shouldThrow<IllegalArgumentException> { KPointer.ROOT + "1" } }
    test("hash on root pointer throws") { shouldThrow<IllegalArgumentException> { KPointer.ROOT + "0#" } }
    test("index adjustment on non-integer segment throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/bar") + "0+1" }
    }
    test("index adjustment resulting in negative index throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/0") + "0-1" }
    }
    test("index adjustment on root throws") { shouldThrow<IllegalArgumentException> { KPointer.ROOT + "0+1" } }
  }

  testSuite("plus(String) - syntax errors") {
    test("empty string throws") { shouldThrow<IllegalArgumentException> { KPointer.ROOT + "" } }
    test("leading zeros in prefix throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo") + "01" } }
    test("absolute JSON Pointer throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo") + "/bar" } }
    test("non-digit start throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo") + "abc" } }
    test("double sign throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0++" } }
    test("sign with no digits throws") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+" } }
    test("characters after hash throw") { shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0#x" } }
    test("leading zeros in adjustment throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+01" }
    }
    test("prefix too large throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo") + "99999999999999999999999" }
    }
    test("adjustment value too large throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+99999999999999999999999" }
    }
    test("invalid character after index adjustment throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+1x" }
    }
    test("trailing chars after hash with index adjustment throws") {
      shouldThrow<IllegalArgumentException> { KPointer.from("/foo/1") + "0+1#x" }
    }
  }

  testSuite("plus(String) - coverage for edge cases") {
    test("hash with adjustment on integer at root depth") {
      KPointer.from("/items/100") + "0+1#" shouldBe RelativePointerResult.Index(101)
    }
    test("key result with negative-looking number strings") {
      KPointer.from("/values/negative") + "0#" shouldBe RelativePointerResult.Key("negative")
    }
    test("pointer result with 0 adjustment and no suffix") {
      KPointer.from("/a/b/c") + "1+0" shouldBe RelativePointerResult.Pointer(KPointer.from("/a/b"))
    }
    test("complex navigation with index adjustment and suffix") {
      KPointer.from("/items/5/props") + "1+10/name" shouldBe
        RelativePointerResult.Pointer(KPointer.from("/items/15/name"))
    }
    test("0 adjustment with hash on non-integer segment") {
      KPointer.from("/foo/bar") + "0+0#" shouldBe RelativePointerResult.Key("bar")
    }
    test("negative-signed number treated as key not index") {
      KPointer.from("/values/-1") + "0#" shouldBe RelativePointerResult.Key("-1")
    }
  }

  testSuite("minus(KPointer)") {
    test("same pointer produces 0") { KPointer.from("/foo/bar") - KPointer.from("/foo/bar") shouldBe "0" }
    test("sibling at same depth") { KPointer.from("/foo/bar") - KPointer.from("/foo/baz") shouldBe "1/baz" }
    test("target is ancestor of base") { KPointer.from("/foo/bar") - KPointer.from("/foo") shouldBe "1" }
    test("target is descendant of base") { KPointer.from("/foo") - KPointer.from("/foo/bar") shouldBe "0/bar" }
    test("root to root produces 0") { KPointer.ROOT - KPointer.ROOT shouldBe "0" }
    test("root to descendant") { KPointer.ROOT - KPointer.from("/foo") shouldBe "0/foo" }
    test("base to root") { KPointer.from("/foo/bar") - KPointer.ROOT shouldBe "2" }
    test("completely different subtrees") { KPointer.from("/a/b") - KPointer.from("/c/d") shouldBe "2/c/d" }
    test("partial common prefix") { KPointer.from("/a/b/c") - KPointer.from("/a/x/y") shouldBe "2/x/y" }
    test("encodes special characters in result") {
      KPointer.from("/foo/bar") - KPointer.from("/foo/a~1b") shouldBe "1/a~1b"
    }
    test("encodes tilde in result") { KPointer.from("/foo/bar") - KPointer.from("/foo/a~0b") shouldBe "1/a~0b" }

    testSuite("roundtrip: base + (base - target) == Pointer(target)") {
      test("sibling") {
        val base = KPointer.from("/foo/bar")
        val target = KPointer.from("/foo/baz")
        base + (base - target) shouldBe RelativePointerResult.Pointer(target)
      }
      test("ancestor") {
        val base = KPointer.from("/foo/bar/baz")
        val target = KPointer.from("/foo")
        base + (base - target) shouldBe RelativePointerResult.Pointer(target)
      }
      test("cross-subtree") {
        val base = KPointer.from("/a/b")
        val target = KPointer.from("/c/d")
        base + (base - target) shouldBe RelativePointerResult.Pointer(target)
      }
      test("root to root") {
        KPointer.ROOT + (KPointer.ROOT - KPointer.ROOT) shouldBe RelativePointerResult.Pointer(KPointer.ROOT)
      }
      test("base to root") {
        val base = KPointer.from("/foo/bar")
        base + (base - KPointer.ROOT) shouldBe RelativePointerResult.Pointer(KPointer.ROOT)
      }
    }
  }

  testSuite("fromKPointer") {
    test("empty string returns ROOT") { KPointer.fromKPointer("") shouldBe KPointer.ROOT }

    test("single segment") {
      val pointer = KPointer.fromKPointer("/foo")

      pointer.depth shouldBe 1
      pointer[0] shouldBe "foo"
    }

    test("multi-segment with RFC 6901 escapes") {
      val pointer = KPointer.fromKPointer("/a~1b/m~0n")

      pointer[0] shouldBe "a/b"
      pointer[1] shouldBe "m~n"
    }

    test("path not starting with slash is rejected") {
      shouldThrow<IllegalArgumentException> { KPointer.fromKPointer("foo") }
    }
  }

  testSuite("fromDotNotation") {
    test("empty string returns ROOT") { KPointer.fromDotNotation("") shouldBe KPointer.ROOT }

    test("single dot returns ROOT") { KPointer.fromDotNotation(".") shouldBe KPointer.ROOT }

    test("double dot returns ROOT") { KPointer.fromDotNotation("..") shouldBe KPointer.ROOT }

    test("triple dot returns ROOT") { KPointer.fromDotNotation("...") shouldBe KPointer.ROOT }

    test("single segment") { KPointer.fromDotNotation("foo") shouldBe KPointer.fromKPointer("/foo") }

    test("single segment with leading dot") { KPointer.fromDotNotation(".foo") shouldBe KPointer.fromKPointer("/foo") }

    test("two segments") { KPointer.fromDotNotation("foo.bar") shouldBe KPointer.fromKPointer("/foo/bar") }

    test("two segments with leading dot") {
      KPointer.fromDotNotation(".foo.bar") shouldBe KPointer.fromKPointer("/foo/bar")
    }

    test("numeric-looking segment is preserved as a string") {
      KPointer.fromDotNotation("foo.0.bar") shouldBe KPointer.fromKPointer("/foo/0/bar")
    }

    test("slash is not a separator") {
      val pointer = KPointer.fromDotNotation("foo/bar")

      pointer.depth shouldBe 1
      pointer[0] shouldBe "foo/bar"
    }

    test("tilde escapes are not decoded") {
      val pointer = KPointer.fromDotNotation("foo~1bar")

      pointer.depth shouldBe 1
      pointer[0] shouldBe "foo~1bar"
    }

    test("trailing dot is rejected") { shouldThrow<IllegalArgumentException> { KPointer.fromDotNotation("foo.") } }

    test("consecutive dots in the middle are rejected") {
      shouldThrow<IllegalArgumentException> { KPointer.fromDotNotation("foo..bar") }
    }

    test("double leading dot is rejected") {
      shouldThrow<IllegalArgumentException> { KPointer.fromDotNotation("..foo") }
    }
  }

  testSuite("toDotNotation") {
    test("ROOT returns single dot") { KPointer.ROOT.toDotNotation() shouldBe "." }

    test("single segment") { KPointer.fromKPointer("/foo").toDotNotation() shouldBe "foo" }

    test("two segments") { KPointer.fromKPointer("/foo/bar").toDotNotation() shouldBe "foo.bar" }

    test("numeric segment preserved") { KPointer.fromKPointer("/foo/0/bar").toDotNotation() shouldBe "foo.0.bar" }

    test("slash in a segment is emitted verbatim") {
      // "/a~1b" decodes to a single segment "a/b"; dot notation does not treat '/' specially
      KPointer.fromKPointer("/a~1b").toDotNotation() shouldBe "a/b"
    }

    test("segment containing dot is rejected") {
      // '.' itself is fine in RFC 6901, no escape needed; dot notation cannot represent it.
      val pointer = KPointer.fromKPointer("/a.b")

      pointer.depth shouldBe 1
      pointer[0] shouldBe "a.b"
      shouldThrow<IllegalArgumentException> { pointer.toDotNotation() }
    }
  }

  testSuite("dot pointer round-trip: pointer -> dot -> pointer") {
    test("ROOT") { KPointer.fromDotNotation(KPointer.ROOT.toDotNotation()) shouldBe KPointer.ROOT }

    test("single segment") {
      val original = KPointer.fromKPointer("/foo")

      KPointer.fromDotNotation(original.toDotNotation()) shouldBe original
    }

    test("simple multi-segment pointer") {
      val original = KPointer.fromKPointer("/foo/bar/baz")

      KPointer.fromDotNotation(original.toDotNotation()) shouldBe original
    }

    test("numeric segments") {
      val original = KPointer.fromKPointer("/users/0/name")

      KPointer.fromDotNotation(original.toDotNotation()) shouldBe original
    }

    test("segment containing slash") {
      // "/a~1b" decodes to a single segment "a/b"
      val original = KPointer.fromKPointer("/a~1b")

      KPointer.fromDotNotation(original.toDotNotation()) shouldBe original
    }
  }

  testSuite("dot pointer round-trip: dot -> pointer -> dot") {
    test("empty string canonicalizes to single dot") { KPointer.fromDotNotation("").toDotNotation() shouldBe "." }

    test("single dot is stable") { KPointer.fromDotNotation(".").toDotNotation() shouldBe "." }

    test("all-dots canonicalizes to single dot") {
      KPointer.fromDotNotation("..").toDotNotation() shouldBe "."
      KPointer.fromDotNotation("...").toDotNotation() shouldBe "."
    }

    test("single segment is stable") { KPointer.fromDotNotation("foo").toDotNotation() shouldBe "foo" }

    test("leading-dot input drops the leading dot on round-trip") {
      KPointer.fromDotNotation(".foo.bar").toDotNotation() shouldBe "foo.bar"
    }

    test("multi-segment is stable") { KPointer.fromDotNotation("foo.bar.baz").toDotNotation() shouldBe "foo.bar.baz" }

    test("numeric segments are stable") {
      KPointer.fromDotNotation("users.0.name").toDotNotation() shouldBe "users.0.name"
    }
  }

  testSuite("from dispatcher") {
    test("slash-prefixed input is parsed as a JSON Pointer") {
      KPointer.from("/foo/bar") shouldBe KPointer.fromKPointer("/foo/bar")
    }

    test("hash-prefixed input is parsed as a URI fragment") {
      KPointer.from("#/foo/bar") shouldBe KPointer.fromFragment("#/foo/bar")
    }

    test("dot-notation input is parsed as dot notation") {
      KPointer.from("foo.bar") shouldBe KPointer.fromDotNotation("foo.bar")
    }

    test("empty string is parsed as dot notation (returns ROOT)") { KPointer.from("") shouldBe KPointer.ROOT }

    test("leading-dot dot-notation input is dispatched to fromDotNotation") {
      KPointer.from(".foo.bar") shouldBe KPointer.fromDotNotation(".foo.bar")
    }

    test("malformed dot input surfaces fromDotNotation's exception") {
      shouldThrow<IllegalArgumentException> { KPointer.from("foo..bar") }
    }

    test("fragment-only '#' yields ROOT via fromFragment") { KPointer.from("#") shouldBe KPointer.ROOT }
  }
}

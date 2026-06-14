# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- `KpaPrimitive` now exposes typed accessors (`isString`, `isBoolean`, `isNumber`, `isNull`, `stringOrNull`,
  `booleanOrNull`, `doubleOrNull`, `longOrNull`) and `renderedString()` for inspecting and unwrapping leaf values
  without depending on a concrete adapter type.

## [0.1.0] - 2026-06-14

### Added

Initial release, after migration from the original [cw-json](https://codeberg.org/commonsguy/cw-json) project.

[Unreleased]: https://codeberg.org/commonsguy/kPointer/compare/0.1.0...HEAD
[0.1.0]: https://codeberg.org/commonsguy/kPointer/releases/tag/0.1.0

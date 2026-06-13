# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- `kpointer-kxs`: convenience extensions on `JsonElement`, `JsonObject`, and `JsonArray`
  for pointer-based reads (`get` operator, `elementAt`), typed-shape accessors
  (`objectAt`, `arrayAt`, `primitiveAt`), pointer-aware membership (`contains`), and
  in-place mutations (`mutate`). Typed accessors throw `IllegalArgumentException` on type
  mismatch and return `null` only for absent paths.

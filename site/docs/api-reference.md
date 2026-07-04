---
icon: lucide/book-open
---

# API Reference

The complete API documentation for every kPointer module is generated from the KDoc comments with
[Dokka](https://kotlinlang.org/docs/dokka-introduction.html) and published as part of this site.

<div class="grid cards" markdown>

- :material-book-open-variant: **[Browse the generated API docs →](api/index.html)**

    Package and member reference for `kpointer-core`, `kpointer-adapter`, `kpointer-kxs`,
    `kpointer-yamlkt`, and `kpointer-ksoup`, with a version selector for earlier releases.

</div>

!!! note "Generated content"

    The `api/` directory is produced by Dokka during the publish step and is not committed to the
    repository. If you are building the site locally and the link above 404s, generate the API docs
    first:

    ```shell
    ./gradlew dokkaGeneratePublicationHtml
    ```

    This writes the HTML into `site/docs/api/`, which `zensical build` then copies into the site
    output at `/api/`.

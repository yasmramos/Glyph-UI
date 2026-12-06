# Glyph UI Examples

Standalone Maven project containing runnable example applications for the
[Glyph UI](../README.md) toolkit. Keeping the demos out of the library jar
means the published `io.github.yasmramos.glyphui:glyph-ui` artifact stays clean (no main
class, no demo resources).

## Contents

| Example | Entry point | Description |
|---------|-------------|-------------|
| Glyph Studio workspace | `io.github.yasmramos.glyphui.examples.App` | A realistic 1280x820 project workspace: menu bar, toolbar, explorer tree, tabbed overview/issues/settings dashboard, tables, forms and overlays |
| Declarative DSL demo | `src/main/resources/demo/ui.glyph` + `app.css` | Compose-style `.glyph` DSL + CSS subset loaded by `UiLoader` |

## Requirements

- Java 17+
- Maven 3.6+
- The `glyph-ui` library installed in your local repository

## Running

From the repository root, install the library first:

```bash
mvn install -DskipTests -Djacoco.skip=true
```

Then run an example from this directory:

```bash
cd glyph-ui-examples
mvn exec:java            # runs io.github.yasmramos.glyphui.examples.App
```

On macOS add the required JVM argument:

```bash
mvn exec:java -Dexec.vmArgs="-XstartOnFirstThread"
```

## Adding new examples

1. Create a class under `src/main/java/io/github/yasmramos/glyphui/examples/`.
2. Put any markup/CSS assets under `src/main/resources/`.
3. All code, comments and documentation in this project must be written in
   English.

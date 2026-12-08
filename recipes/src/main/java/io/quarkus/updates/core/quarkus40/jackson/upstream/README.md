# Jackson 3 migration recipes copied from rewrite-jackson

This package is a copy of the Java recipes of [rewrite-jackson](https://github.com/openrewrite/rewrite-jackson)
**v1.64.0** (Apache License 2.0, copyright and license headers kept as is).

OpenRewrite does not publish its recent releases to Maven Central anymore and the last `rewrite-jackson` available
there lacks fixes we need for the Jackson 3 migration of Quarkus 4, hence the copy.

## What comes from upstream

| Upstream (`rewrite-jackson`) | Here (`recipes` module) |
|---|---|
| `src/main/java/org/openrewrite/java/jackson/*.java` | `src/main/java/io/quarkus/updates/core/quarkus40/jackson/upstream/*.java` |
| `src/main/resources/META-INF/rewrite/jackson-2-3.yml` | `src/main/resources/META-INF/rewrite/jackson-2-3.yml` |
| `src/main/resources/META-INF/rewrite/jackson-best-practices.yml` | `src/main/resources/META-INF/rewrite/jackson-best-practices.yml` |
| `src/main/resources/META-INF/rewrite/jackson-missing-dependencies.yml` | `src/main/resources/META-INF/rewrite/jackson-missing-dependencies.yml` |
| `src/main/resources/META-INF/rewrite/classpath.tsv.gz` (Jackson type tables for the recipes) | `src/main/resources/META-INF/rewrite/classpath.tsv.gz` |

Not copied:

- The Codehaus Jackson 1 to Jackson 2 migration, which is of no use when updating to Quarkus 4:
  the `org.openrewrite.java.jackson.codehaus` package and `codehaus-to-fasterxml.yml`.
- `category.yml` and `recipes.csv`.

## What was changed

- The `org.openrewrite.java.jackson` package, and thus the prefix of all the recipe names, was renamed to
  `io.quarkus.updates.core.quarkus40.jackson.upstream`, so that the copy never clashes with `rewrite-jackson` itself.
- `jackson-2-3.yml`: `UpgradeJackson_2_3` does not run `CodehausToFasterXML`, which was not copied. Besides, it adds a useless
  direct `jackson-databind` dependency to Quarkus applications. The change is enclosed in a `QUARKUS CHANGE` comment block.
- Changes required by the OpenRewrite version this project builds against, older than the one upstream targets.
  Each of them is enclosed in a `QUARKUS CHANGE - START` / `QUARKUS CHANGE - END` comment block quoting the upstream code:
  - `ModuleStillOnJackson2`: `ModuleHasDependency` has no `onlyDirect` argument yet.
  - `MigrateMapperSettersToBuilder`, `MigrateFactorySettersToBuilder`, `CommentMutatorsInObjectMapperSubclasses`:
    TODO line comments go through `OldRewriteCompat`, as they would otherwise comment out the code following them.

Nothing else should be changed here: what Quarkus adds lives in the parent package
(`io.quarkus.updates.core.quarkus40.jackson`) and is wired in `quarkus-updates/core/4.0.alpha1.yaml`.

## Updating the copy

Copy the files again from the new tag, apply the package rename and reapply the `QUARKUS CHANGE` blocks, if still needed.
The upstream tests are copied in the `recipes-tests` module, in the same package.

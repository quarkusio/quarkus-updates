# Tests copied from rewrite-jackson

These tests come from [rewrite-jackson](https://github.com/openrewrite/rewrite-jackson) v1.64.0 (Apache License 2.0)
and cover the recipes copied to `io.quarkus.updates.core.quarkus40.jackson.upstream` in the `recipes` module.

Apart from the package rename, they were adapted to the OpenRewrite version this project builds against:

- `RecipeQualityValidation` and `RecipeSpec.afterParser()` do not exist yet: their uses were removed.
- The three Gradle tests of `Jackson3DependenciesTest` relying on the Gradle Tooling API were removed.
- `KotlinMigrateMapperSettersToBuilderTest` and `KotlinUpgradeJackson_2_3Test` were removed:
  the Kotlin parser does not run on this module's test classpath.
- The tests of the Codehaus Jackson 1 recipes were not copied, as the recipes themselves were not.
- Two tests of `ReplacePropertyNamingStrategyConstantsTest` are `@Disabled` with a reason starting with `QUARKUS:`,
  as their outcome depends on a more recent `ChangeType`.

Tests for what Quarkus adds on top live in the parent package.

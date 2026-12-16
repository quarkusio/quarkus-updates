package io.quarkus.updates.migrations;

import static org.openrewrite.properties.Assertions.properties;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.openrewrite.test.RecipeSpec;
import org.openrewrite.test.RewriteTest;

/**
 * Checks that migrations are applied the way the Quarkus tooling does: only the entry point recipe, and what it references.
 */
class MigrationTestUtilTest implements RewriteTest {

    @Override
    public void defaults(RecipeSpec spec) {
        MigrationTestUtil.recipe(spec, Path.of("test-migrations", "io.example", "example", "rename-key.yaml"));
    }

    @Test
    void appliesTheEntryPointAndWhatItReferences() {
        //language=properties
        rewriteRun(properties(
                """
                        example.old=value
                        """,
                """
                        example.new=value
                        """,
                spec -> spec.path("src/main/resources/application.properties")));
    }

    @Test
    void doesNotApplyTheOtherRecipesOfTheFile() {
        //language=properties
        rewriteRun(properties(
                """
                        other.old=value
                        """,
                spec -> spec.path("src/main/resources/application.properties")));
    }
}

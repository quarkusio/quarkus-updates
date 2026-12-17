package io.quarkus.updates.migrations;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

import org.openrewrite.config.Environment;
import org.openrewrite.config.YamlResourceLoader;
import org.openrewrite.test.RecipeSpec;
import org.yaml.snakeyaml.Yaml;

/**
 * Loads an optional migration for a test the way the Quarkus tooling applies it: only the first recipe of the file, the
 * entry point of the migration, is applied. The other recipes of the file are only available to be referenced by it.
 */
public final class MigrationTestUtil {

    private MigrationTestUtil() {
    }

    /**
     * @param migrationFile the path of the migration file on the classpath, for instance
     *        {@code quarkus-migrations/io.quarkus/quarkus-hibernate-orm-panache/my-migration.yaml}
     */
    public static RecipeSpec recipe(RecipeSpec spec, Path migrationFile) {
        final String entryPoint = entryPointName(migrationFile);
        try (InputStream in = open(migrationFile)) {
            return spec.recipe(Environment.builder()
                    .scanRuntimeClasspath()
                    .load(new YamlResourceLoader(in, URI.create("rewrite.yml"), new Properties()))
                    .build()
                    .activateRecipes(entryPoint));
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to open migration file " + migrationFile, e);
        }
    }

    /**
     * @return the name of the first recipe of the file
     */
    public static String entryPointName(Path migrationFile) {
        try (InputStream in = open(migrationFile)) {
            for (Object document : new Yaml().loadAll(in)) {
                if (document instanceof Map<?, ?> recipe && String.valueOf(recipe.get("type")).endsWith("/recipe")) {
                    return (String) recipe.get("name");
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to read migration file " + migrationFile, e);
        }
        throw new IllegalArgumentException("No recipe found in " + migrationFile);
    }

    private static InputStream open(Path migrationFile) {
        final InputStream in = MigrationTestUtil.class.getClassLoader().getResourceAsStream(migrationFile.toString());
        if (in == null) {
            throw new IllegalArgumentException("Migration file not found on the classpath: " + migrationFile);
        }
        return in;
    }
}

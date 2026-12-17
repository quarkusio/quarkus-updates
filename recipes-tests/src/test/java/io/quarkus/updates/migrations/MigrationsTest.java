package io.quarkus.updates.migrations;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import org.yaml.snakeyaml.Yaml;

/**
 * Checks the layout and the metadata of the optional migrations, that the Quarkus tooling relies on to find, list and
 * apply them.
 */
class MigrationsTest {

    private static final String MIGRATIONS = "quarkus-migrations";

    @Test
    void migrationsFollowTheExpectedLayoutAndMetadata() throws Exception {
        withDirectory(MIGRATIONS, migrationsDir -> {
            final Set<String> ids = new HashSet<>();
            for (Path file : migrationFiles(migrationsDir)) {
                final Path relative = migrationsDir.relativize(file);
                // quarkus-migrations/<groupId>/<artifactId>/<migration-id>.yaml
                assertThat(relative.getNameCount())
                        .as("%s must be in a <groupId>/<artifactId> directory", relative)
                        .isEqualTo(3);

                final String fileName = file.getFileName().toString();
                final String id = fileName.substring(0, fileName.lastIndexOf('.'));
                assertThat(ids.add(id)).as("the migration id '%s' must be unique", id).isTrue();

                final Map<String, Object> entryPoint = entryPoint(file);
                assertThat(entryPoint).as("%s must contain a recipe", relative).isNotNull();
                // they are shown to the user when listing the migrations
                assertThat(entryPoint.get("displayName")).as("displayName of %s", relative).isInstanceOf(String.class);
                assertThat(String.valueOf(entryPoint.get("description")).strip())
                        .as("description of %s", relative).isNotEmpty().isNotEqualTo("null");
            }
        });
    }

    private static List<Path> migrationFiles(Path migrationsDir) throws IOException {
        try (Stream<Path> files = Files.walk(migrationsDir)) {
            return files.filter(Files::isRegularFile)
                    .filter(f -> f.getFileName().toString().matches("^.+\\.ya?ml$"))
                    .sorted()
                    .toList();
        }
    }

    /**
     * The entry point of a migration is the first recipe of the file.
     */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> entryPoint(Path file) throws IOException {
        try (var in = Files.newInputStream(file)) {
            for (Object document : new Yaml().loadAll(in)) {
                if (document instanceof Map<?, ?> recipe && String.valueOf(recipe.get("type")).endsWith("/recipe")) {
                    return (Map<String, Object>) recipe;
                }
            }
        }
        return null;
    }

    private interface DirectoryConsumer {
        void accept(Path dir) throws Exception;
    }

    /**
     * The recipes are a dependency of the tests, so their resources are either in a directory or in a jar.
     */
    private static void withDirectory(String name, DirectoryConsumer consumer) throws Exception {
        final URL url = MigrationsTest.class.getClassLoader().getResource(name);
        assertThat(url).as("%s must exist in the recipes", name).isNotNull();
        final URI uri = url.toURI();
        if ("jar".equals(uri.getScheme())) {
            try (FileSystem fs = FileSystems.newFileSystem(uri, Map.of())) {
                consumer.accept(fs.getPath(name));
            }
        } else {
            consumer.accept(Path.of(uri));
        }
    }
}

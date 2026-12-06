package de.evoal.core.junit.resources;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class ResourceUtilsTest {
    private static final String NESTED = "de/evoal/core/junit/resources/nested/first.txt";

    private static final String SECOND = "de/evoal/core/junit/resources/second.txt";

    @TempDir
    Path folder;

    private final ClassLoader loader = ResourceUtilsTest.class.getClassLoader();

    @Nested
    @DisplayName("given resources of the class path")
    class ExistingResources {
        @Test
        public void aNestedResourceIsCopiedIntoFoldersThatDidNotExist() throws IOException {
            // when
            final List<Path> copies = ResourceUtils.copyFromClasspath(loader, folder, NESTED);

            // then
            final Path copy = folder.resolve(NESTED);
            final List<Path> expected = List.of(copy);
            final String text = Files.readString(copy);
            Assertions.assertEquals(expected, copies);
            Assertions.assertEquals("first\n", text);
        }

        @Test
        public void anExistingCopyIsReplaced() throws IOException {
            // given
            final Path copy = folder.resolve(SECOND);
            final Path parent = copy.getParent();
            Files.createDirectories(parent);
            Files.writeString(copy, "old");

            // when
            ResourceUtils.copyFromClasspath(loader, folder, SECOND);

            // then
            final String text = Files.readString(copy);
            Assertions.assertEquals("second\n", text);
        }

        @Test
        public void severalResourcesAreCopiedInTheOrderOfTheirNames() throws IOException {
            // when
            final List<Path> copies = ResourceUtils.copyFromClasspath(loader, folder, SECOND, NESTED);

            // then
            final Path second = folder.resolve(SECOND);
            final Path nested = folder.resolve(NESTED);
            final List<Path> expected = List.of(second, nested);
            final String text = Files.readString(second);
            Assertions.assertEquals(expected, copies);
            Assertions.assertEquals("second\n", text);
        }

        @Test
        public void theCreatedFoldersAreReadableAndWritable() throws IOException {
            // when
            final List<Path> copies = ResourceUtils.copyFromClasspath(loader, folder, NESTED);

            // then
            final Path parent = copies.getFirst().getParent();
            final boolean readable = Files.isReadable(parent);
            final boolean writable = Files.isWritable(parent);
            final Path file = parent.resolve("written.txt");
            final Path written = Files.writeString(file, "written");
            final boolean exists = Files.exists(written);
            Assertions.assertTrue(readable);
            Assertions.assertTrue(writable);
            Assertions.assertTrue(exists);
        }
    }

    @Nested
    @DisplayName("given a name that the class path does not have")
    class MissingResource {
        @Test
        public void theNameIsRejected() {
            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> ResourceUtils.copyFromClasspath(loader, folder, "de/evoal/core/junit/missing.txt"));

            // then
            final String message = error.getMessage();
            final boolean namesTheResource = message.contains("'de/evoal/core/junit/missing.txt'");
            Assertions.assertTrue(namesTheResource, message);
        }
    }

    @Nested
    @DisplayName("given a name that leaves the folder")
    class NameOutsideTheFolder {
        @Test
        public void anAbsoluteNameIsRejected() {
            // given
            final Path absolute = folder.resolveSibling(SECOND);
            final String name = absolute.toString();

            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> ResourceUtils.copyFromClasspath(loader, folder, name));

            // then
            final String message = error.getMessage();
            final boolean leavesTheFolder = message.contains("leaves the folder");
            final boolean exists = Files.exists(absolute);
            Assertions.assertTrue(leavesTheFolder, message);
            Assertions.assertFalse(exists);
        }

        @Test
        public void aNameWithParentStepsIsRejectedAndNothingIsCopied() {
            // when
            final IllegalArgumentException error = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> ResourceUtils.copyFromClasspath(loader, folder, "../" + SECOND));

            // then
            final String message = error.getMessage();
            final boolean leavesTheFolder = message.contains("leaves the folder");
            final Path outside = folder.resolveSibling(SECOND);
            final boolean exists = Files.exists(outside);
            Assertions.assertTrue(leavesTheFolder, message);
            Assertions.assertFalse(exists);
        }
    }
}

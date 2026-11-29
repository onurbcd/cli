package com.onurbcd.cli.config.property;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assumptions.assumeThat;

class AdminPathsValidatorTest {

    private static final String STORAGE_VAR = AdminPathsValidator.STORAGE_VAR;
    private static final String FILES_VAR = AdminPathsValidator.FILES_VAR;

    @TempDir
    Path root;

    private static AdminPathsValidator validator(String storage, String files) {
        var properties = new AdminProperties();
        properties.setStoragePath(storage);
        properties.setFilesPath(files);
        return new AdminPathsValidator(properties);
    }

    private Path directory(String name) throws IOException {
        var directory = Files.createDirectory(root.resolve(name));
        chmod(directory, "rwx------");
        return directory;
    }

    private static void assumeNotPrivileged() {
        assumeThat(System.getProperty("user.name")).isNotEqualTo("root");
    }

    private static void chmod(Path path, String permissions) throws IOException {
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString(permissions));
    }

    @Nested
    @DisplayName("afterPropertiesSet")
    class AfterPropertiesSet {

        @Test
        @DisplayName("should accept an existing storage and files directory")
        void givenValidDirectories_whenAfterPropertiesSet_shouldPass() throws IOException {
            var storage = directory("storage");
            var files = directory("files");

            var sut = validator(storage.toString(), files.toString());

            assertThatCode(sut::afterPropertiesSet)
                    .doesNotThrowAnyException();
            assertThat(storage).isDirectory();
        }

        @ParameterizedTest
        @ValueSource(strings = {"rwxr-xr-x", "rwxrwx---", "rwx---r--", "rwx--x---", "rwx-w----"})
        @DisplayName("should reject a storage directory reachable by group or others")
        void givenSharedStorage_whenAfterPropertiesSet_shouldFail(String permissions) throws IOException {
            var storage = directory("storage");
            var files = directory("files").toString();
            chmod(storage, permissions);

            var sut = validator(storage.toString(), files);

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(STORAGE_VAR + " is accessible by other users (" + permissions
                            + "); restrict it, e.g. chmod 700 " + storage);
        }

        @ParameterizedTest
        @ValueSource(strings = {"rwxrwx---", "rwx---rwx", "rwx-w----", "rwx----w-"})
        @DisplayName("should reject a files directory writable by group or others")
        void givenWritableFiles_whenAfterPropertiesSet_shouldFail(String permissions) throws IOException {
            var storage = directory("storage").toString();
            var files = directory("files");
            chmod(files, permissions);

            var sut = validator(storage, files.toString());

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(FILES_VAR + " is accessible by other users (" + permissions
                            + "); restrict it, e.g. chmod go-w " + files);
        }

        @ParameterizedTest
        @ValueSource(strings = {"rwx------", "rwxr-xr-x", "rwxr-x---"})
        @DisplayName("should accept a files directory that others can only read")
        void givenReadOnlySharedFiles_whenAfterPropertiesSet_shouldPass(String permissions) throws IOException {
            var storage = directory("storage").toString();
            var files = directory("files");
            chmod(files, permissions);

            var sut = validator(storage, files.toString());

            assertThatCode(sut::afterPropertiesSet)
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("should create the missing storage directory, including parents")
        void givenMissingStorage_whenAfterPropertiesSet_shouldCreateIt() throws IOException {
            var storage = root.resolve("a").resolve("b").resolve("storage");
            var files = directory("files");

            validator(storage.toString(), files.toString()).afterPropertiesSet();

            assertThat(storage).isDirectory();
            assertThat(Files.getPosixFilePermissions(storage))
                    .isEqualTo(PosixFilePermissions.fromString("rwx------"));
        }

        @Test
        @DisplayName("should normalize the configured paths")
        void givenNonNormalizedPaths_whenAfterPropertiesSet_shouldPass() throws IOException {
            var storage = directory("storage");
            var files = directory("files");

            var sut = validator(storage + "/../storage", files + "/.");

            assertThatCode(sut::afterPropertiesSet)
                    .doesNotThrowAnyException();
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("should reject a null or blank storage path")
        void givenNullOrBlankStorage_whenAfterPropertiesSet_shouldFail(String storage) throws IOException {
            var files = directory("files").toString();

            var sut = validator(storage, files);

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(STORAGE_VAR + " must be set (see .env.example)");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("should reject a null or blank files path")
        void givenNullOrBlankFiles_whenAfterPropertiesSet_shouldFail(String files) throws IOException {
            var storage = directory("storage").toString();

            var sut = validator(storage, files);

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(FILES_VAR + " must be set (see .env.example)");
        }

        @Test
        @DisplayName("should reject a storage path with an invalid character")
        void givenInvalidStorage_whenAfterPropertiesSet_shouldFail() {
            var sut = validator("/bad\0path", root.toString());

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(STORAGE_VAR + " is not a valid path: /bad\0path")
                    .hasCauseInstanceOf(java.nio.file.InvalidPathException.class);
        }

        @Test
        @DisplayName("should reject a relative storage path")
        void givenRelativeStorage_whenAfterPropertiesSet_shouldFail() {
            var sut = validator("storage", root.toString());

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(STORAGE_VAR + " must be an absolute path: storage");
        }

        @Test
        @DisplayName("should reject a relative files path")
        void givenRelativeFiles_whenAfterPropertiesSet_shouldFail() throws IOException {
            var storage = directory("storage").toString();

            var sut = validator(storage, "files");

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(FILES_VAR + " must be an absolute path: files");
        }

        @Test
        @DisplayName("should reject a storage path that is a regular file")
        void givenStorageIsFile_whenAfterPropertiesSet_shouldFail() throws IOException {
            var storage = Files.createFile(root.resolve("storage"));

            var sut = validator(storage.toString(), root.toString());

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(STORAGE_VAR + " cannot be created: " + storage)
                    .hasCauseInstanceOf(IOException.class);
        }

        @Test
        @DisplayName("should reject a missing files directory")
        void givenMissingFiles_whenAfterPropertiesSet_shouldFail() throws IOException {
            var storage = directory("storage").toString();
            var files = root.resolve("missing");

            var sut = validator(storage, files.toString());

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(FILES_VAR + " is not an existing directory: " + files);
            assertThat(files).doesNotExist();
        }

        @Test
        @DisplayName("should reject a files path that is a regular file")
        void givenFilesIsFile_whenAfterPropertiesSet_shouldFail() throws IOException {
            var storage = directory("storage").toString();
            var files = Files.createFile(root.resolve("files"));

            var sut = validator(storage, files.toString());

            assertThatThrownBy(sut::afterPropertiesSet)
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(FILES_VAR + " is not an existing directory: " + files);
        }

        @Test
        @DisplayName("should reject an unreadable files directory")
        void givenUnreadableFiles_whenAfterPropertiesSet_shouldFail() throws IOException {
            assumeNotPrivileged();
            var storage = directory("storage").toString();
            var files = directory("files");
            chmod(files, "---------");

            try {
                var sut = validator(storage, files.toString());

                assertThatThrownBy(sut::afterPropertiesSet)
                        .isExactlyInstanceOf(IllegalStateException.class)
                        .hasMessage(FILES_VAR + " is not readable: " + files);
            } finally {
                chmod(files, "rwx------");
            }
        }

        @Test
        @DisplayName("should reject a read-only storage directory")
        void givenReadOnlyStorage_whenAfterPropertiesSet_shouldFail() throws IOException {
            assumeNotPrivileged();
            var storage = directory("storage");
            var files = directory("files").toString();
            chmod(storage, "r-x------");

            try {
                var sut = validator(storage.toString(), files);

                assertThatThrownBy(sut::afterPropertiesSet)
                        .isExactlyInstanceOf(IllegalStateException.class)
                        .hasMessage(STORAGE_VAR + " is not readable and writable: " + storage);
            } finally {
                chmod(storage, "rwx------");
            }
        }

        @Test
        @DisplayName("should reject an unreadable storage directory")
        void givenUnreadableStorage_whenAfterPropertiesSet_shouldFail() throws IOException {
            assumeNotPrivileged();
            var storage = directory("storage");
            var files = directory("files").toString();
            chmod(storage, "-wx------");

            try {
                var sut = validator(storage.toString(), files);

                assertThatThrownBy(sut::afterPropertiesSet)
                        .isExactlyInstanceOf(IllegalStateException.class)
                        .hasMessage(STORAGE_VAR + " is not readable and writable: " + storage);
            } finally {
                chmod(storage, "rwx------");
            }
        }
    }

    @Nested
    @DisplayName("createIfMissing")
    class CreateIfMissing {

        @Test
        @DisplayName("should create the directory without POSIX attributes on non-POSIX file systems")
        void givenNonPosix_whenCreateIfMissing_shouldCreateDirectory() {
            var storage = root.resolve("plain");

            AdminPathsValidator.createIfMissing(storage, false);

            assertThat(storage).isDirectory();
        }
    }

    @Nested
    @DisplayName("requireNotShared")
    class RequireNotShared {

        @Test
        @DisplayName("should skip the check on non-POSIX file systems")
        void givenNonPosix_whenRequireNotShared_shouldNotFail() throws IOException {
            var shared = directory("shared");
            chmod(shared, "rwxrwxrwx");

            var forbidden = Set.of(PosixFilePermission.OTHERS_WRITE);

            assertThatCode(() -> AdminPathsValidator.requireNotShared(shared, STORAGE_VAR, forbidden, false))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("should fail when the permissions cannot be read")
        void givenMissingPath_whenRequireNotShared_shouldFail() {
            var missing = root.resolve("missing");

            var forbidden = Set.of(PosixFilePermission.OTHERS_WRITE);

            assertThatThrownBy(() -> AdminPathsValidator.requireNotShared(missing, STORAGE_VAR, forbidden, true))
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessage(STORAGE_VAR + " permissions cannot be read: " + missing)
                    .hasCauseInstanceOf(IOException.class);
        }
    }
}

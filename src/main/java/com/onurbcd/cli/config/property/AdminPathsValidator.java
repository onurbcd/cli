package com.onurbcd.cli.config.property;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;

/**
 * Fails the application start-up with a clear message when the configured storage or files directory is missing,
 * relative or not accessible, instead of failing later in the middle of a command.
 */
@Component
@RequiredArgsConstructor
public class AdminPathsValidator implements InitializingBean {

    static final String STORAGE_VAR = "CLI_STORAGE_PATH";
    static final String FILES_VAR = "CLI_FILES_PATH";

    private static final Set<PosixFilePermission> STORAGE_FORBIDDEN = Set.of(
            PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_WRITE, PosixFilePermission.GROUP_EXECUTE,
            PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_WRITE, PosixFilePermission.OTHERS_EXECUTE);

    private static final Set<PosixFilePermission> FILES_FORBIDDEN = Set.of(
            PosixFilePermission.GROUP_WRITE, PosixFilePermission.OTHERS_WRITE);

    private static final boolean POSIX = FileSystems.getDefault().supportedFileAttributeViews().contains("posix");

    private static final Set<PosixFilePermission> OWNER_ONLY = PosixFilePermissions.fromString("rwx------");

    private final AdminProperties config;

    @Override
    public void afterPropertiesSet() {
        var storage = resolve(config.getStoragePath(), STORAGE_VAR);
        createIfMissing(storage, POSIX);
        requireAccessible(storage, STORAGE_VAR, true);
        requireNotShared(storage, STORAGE_VAR, STORAGE_FORBIDDEN, POSIX);

        var files = resolve(config.getFilesPath(), FILES_VAR);
        requireAccessible(files, FILES_VAR, false);
        requireNotShared(files, FILES_VAR, FILES_FORBIDDEN, POSIX);
    }

    private static Path resolve(String value, String variable) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(variable + " must be set (see .env.example)");
        }

        Path path;

        try {
            path = Path.of(value);
        } catch (InvalidPathException e) {
            throw new IllegalStateException(variable + " is not a valid path: " + value, e);
        }

        if (!path.isAbsolute()) {
            throw new IllegalStateException(variable + " must be an absolute path: " + value);
        }

        return path.normalize();
    }

    static void createIfMissing(Path storage, boolean posix) {
        try {
            if (posix) {
                Files.createDirectories(storage, PosixFilePermissions.asFileAttribute(OWNER_ONLY));
            } else {
                Files.createDirectories(storage);
            }
        } catch (IOException e) {
            throw new IllegalStateException(STORAGE_VAR + " cannot be created: " + storage, e);
        }
    }

    private static void requireAccessible(Path path, String variable, boolean writable) {
        if (!Files.isDirectory(path)) {
            throw new IllegalStateException(variable + " is not an existing directory: " + path);
        }

        if (!Files.isReadable(path) || (writable && !Files.isWritable(path))) {
            throw new IllegalStateException(variable + " is not " + (writable ? "readable and writable" : "readable")
                    + ": " + path);
        }
    }

    /**
     * Rejects a directory that other users can reach (POSIX file systems only; skipped elsewhere). The storage holds
     * personal documents, so it must be private to the owner; the files directory only must not be writable by others.
     */
    static void requireNotShared(Path path, String variable, Set<PosixFilePermission> forbidden, boolean posix) {
        if (!posix) {
            return;
        }

        Set<PosixFilePermission> actual;

        try {
            actual = Files.getPosixFilePermissions(path);
        } catch (IOException e) {
            throw new IllegalStateException(variable + " permissions cannot be read: " + path, e);
        }

        if (actual.stream().anyMatch(forbidden::contains)) {
            throw new IllegalStateException(variable + " is accessible by other users (" + PosixFilePermissions.toString(actual)
                    + "); restrict it, e.g. chmod " + (forbidden.equals(STORAGE_FORBIDDEN) ? "700" : "go-w") + " " + path);
        }
    }
}

package com.onurbcd.cli.service;

import com.onurbcd.cli.config.property.AdminProperties;
import com.onurbcd.cli.enums.ErrorCode;
import com.onurbcd.cli.exception.ApiException;
import com.onurbcd.cli.param.MultipartFile;
import com.onurbcd.cli.persistency.entity.Document;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StorageServiceTest {

    private static final String CONTENT = "file content";
    private static final String HASH = "0123456789abcdef0123456789abcdef";

    @TempDir
    private Path root;

    private StorageService service;
    private Document document;

    @BeforeEach
    void setUp() {
        var config = new AdminProperties();
        config.setStoragePath(root.toString());
        service = new StorageService(config);
        document = new Document();
        document.setName("report.pdf");
        document.setPath("balance/2024");
        document.setHash(HASH);
    }

    @AfterEach
    void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private void commit() {
        var synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);
        synchronizations.forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
    }

    private void rollback() {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
    }

    private void storeFile() throws IOException {
        Files.createDirectories(expectedFile().getParent());
        Files.writeString(expectedFile(), CONTENT);
    }

    private void blockFileWithNonEmptyDirectory() throws IOException {
        Files.createDirectories(expectedFile());
        Files.writeString(expectedFile().resolve("child.txt"), CONTENT);
    }

    private MultipartFile upload(InputStream stream) {
        return MultipartFile.builder().originalFilename("report.pdf").contentType("application/pdf").size(12L)
                .inputStream(stream).build();
    }

    private Path expectedFile() {
        return root.resolve("balance/2024").resolve(HASH + ".pdf");
    }

    @Nested
    @DisplayName("saveFile")
    class SaveFile {

        @Test
        @DisplayName("should create the folders and store the content as <hash>.<extension>")
        void shouldStoreFile() {
            var stream = new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8));

            service.saveFile(document, upload(stream));

            assertThat(expectedFile()).hasContent(CONTENT);
        }

        @Test
        @DisplayName("when the file already exists, should fail and keep the existing content")
        void givenExistingFile_shouldFailAndKeepContent() throws IOException {
            Files.createDirectories(expectedFile().getParent());
            Files.writeString(expectedFile(), "old");
            var stream = new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8));
            var file = upload(stream);

            assertThatThrownBy(() -> service.saveFile(document, file))
                    .isInstanceOfSatisfying(ApiException.class, e -> {
                        assertThat(e.getError()).isEqualTo(ErrorCode.FILE_ALREADY_EXISTS);
                        assertThat(e.getMessage()).contains(expectedFile().toAbsolutePath().normalize().toString());
                    });

            assertThat(expectedFile()).hasContent("old");
        }

        @Test
        @DisplayName("when reading the upload fails, should translate the IOException to a storage save error")
        void givenUnreadableUpload_shouldThrowStorageFileSave() {
            var failure = new IOException("disk");
            var file = upload(new InputStream() {
                @Override
                public int read() throws IOException {
                    throw failure;
                }

                @Override
                public int read(byte @NonNull [] buffer, int offset, int length) throws IOException {
                    throw failure;
                }
            });

            assertThatThrownBy(() -> service.saveFile(document, file))
                    .isInstanceOfSatisfying(ApiException.class, e -> {
                        assertThat(e.getError()).isEqualTo(ErrorCode.STORAGE_FILE_SAVE);
                        assertThat(e.getCause()).isSameAs(failure);
                    });
        }

        @Test
        @DisplayName("when the folder cannot be created, should translate the IOException to a storage save error")
        void givenBlockedFolder_shouldThrowStorageFileSave() throws IOException {
            Files.writeString(root.resolve("balance"), "a file where a folder should be");
            var file = upload(new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8)));

            assertThatThrownBy(() -> service.saveFile(document, file))
                    .isInstanceOfSatisfying(ApiException.class, e -> {
                        assertThat(e.getError()).isEqualTo(ErrorCode.STORAGE_FILE_SAVE);
                        assertThat(e.getCause()).isInstanceOf(IOException.class);
                    });
        }
    }

    @Nested
    @DisplayName("path containment")
    class PathContainment {

        @ParameterizedTest
        @ValueSource(strings = {"../outside", "balance/../../outside", "/etc", "..", "../" + "storage-sibling"})
        @DisplayName("saveFile should reject paths resolving outside the base directory and write nothing")
        void saveFile_shouldRejectEscapingPath(String path) {
            document.setPath(path);
            var file = upload(new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8)));

            assertThatThrownBy(() -> service.saveFile(document, file))
                    .isInstanceOfSatisfying(ApiException.class,
                            e -> assertThat(e.getError()).isEqualTo(ErrorCode.PATH_OUTSIDE_STORAGE));
            assertThat(root).isEmptyDirectory();
        }

        @ParameterizedTest
        @ValueSource(strings = {"../outside", "balance/../../outside", "/etc"})
        @DisplayName("deleteFile should reject paths resolving outside the base directory")
        void deleteFile_shouldRejectEscapingPath(String path) {
            document.setPath(path);

            assertThatThrownBy(() -> service.deleteFile(document))
                    .isInstanceOfSatisfying(ApiException.class,
                            e -> assertThat(e.getError()).isEqualTo(ErrorCode.PATH_OUTSIDE_STORAGE));
        }

        @Test
        @DisplayName("should accept a path with '..' that stays inside the base directory")
        void shouldAcceptInternalDotDot() {
            document.setPath("balance/../balance/2024");
            var file = upload(new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8)));

            service.saveFile(document, file);

            assertThat(expectedFile()).hasContent(CONTENT);
        }
    }

    @Nested
    @DisplayName("deleteFile")
    class DeleteFile {

        @Test
        @DisplayName("when the file exists, should delete only that file")
        void givenFile_shouldDelete() throws IOException {
            Files.createDirectories(expectedFile().getParent());
            Files.writeString(expectedFile(), CONTENT);
            var sibling = expectedFile().resolveSibling("other.pdf");
            Files.writeString(sibling, CONTENT);

            service.deleteFile(document);

            assertThat(expectedFile()).doesNotExist();
            assertThat(sibling).exists();
        }

        @Test
        @DisplayName("when the file does not exist, should not throw")
        void givenMissingFile_shouldNotThrow() {
            assertThatCode(() -> service.deleteFile(document)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("when the file cannot be deleted, should translate the IOException to a storage delete error")
        void givenUndeletableFile_shouldThrowStorageFileDelete() throws IOException {
            Files.createDirectories(expectedFile());
            Files.writeString(expectedFile().resolve("child.txt"), CONTENT);

            assertThatThrownBy(() -> service.deleteFile(document))
                    .isInstanceOfSatisfying(ApiException.class, e -> {
                        assertThat(e.getError()).isEqualTo(ErrorCode.STORAGE_FILE_DELETE);
                        assertThat(e.getCause()).isInstanceOf(IOException.class);
                    });
        }
    }

    @Nested
    @DisplayName("transaction awareness")
    class TransactionAwareness {

        @BeforeEach
        void startTransaction() {
            TransactionSynchronizationManager.initSynchronization();
        }

        private void save() {
            service.saveFile(document, upload(new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8))));
        }

        @Test
        @DisplayName("saveFile should write immediately and keep the file when the transaction commits")
        void saveFile_whenCommitted_shouldKeepFile() {
            save();

            assertThat(expectedFile()).hasContent(CONTENT);
            assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(1);

            commit();

            assertThat(expectedFile()).hasContent(CONTENT);
        }

        @Test
        @DisplayName("saveFile should remove the written file when the transaction rolls back")
        void saveFile_whenRolledBack_shouldRemoveFile() {
            save();

            rollback();

            assertThat(expectedFile()).doesNotExist();
        }

        @Test
        @DisplayName("saveFile should not fail the rollback when the cleanup itself fails")
        void saveFile_whenCleanupFails_shouldNotThrow() throws IOException {
            save();
            Files.delete(expectedFile());
            blockFileWithNonEmptyDirectory();

            assertThatCode(StorageServiceTest.this::rollback).doesNotThrowAnyException();

            assertThat(expectedFile().resolve("child.txt")).exists();
        }

        @Test
        @DisplayName("saveFile should not register a cleanup nor touch an existing file when it already exists")
        void saveFile_whenFileExists_shouldNotRegisterCleanup() throws IOException {
            storeFile();

            assertThatThrownBy(this::save)
                    .isInstanceOfSatisfying(ApiException.class,
                            e -> assertThat(e.getError()).isEqualTo(ErrorCode.FILE_ALREADY_EXISTS));

            assertThat(TransactionSynchronizationManager.getSynchronizations()).isEmpty();
            assertThat(expectedFile()).hasContent(CONTENT);
        }

        @Test
        @DisplayName("deleteFile should defer the deletion until the transaction commits")
        void deleteFile_shouldDeleteOnlyAfterCommit() throws IOException {
            storeFile();

            service.deleteFile(document);

            assertThat(expectedFile()).exists();

            commit();

            assertThat(expectedFile()).doesNotExist();
        }

        @Test
        @DisplayName("deleteFile should keep the file when the transaction rolls back")
        void deleteFile_whenRolledBack_shouldKeepFile() throws IOException {
            storeFile();

            service.deleteFile(document);
            rollback();

            assertThat(expectedFile()).hasContent(CONTENT);
        }

        @Test
        @DisplayName("deleteFile should only log when the deferred deletion fails after the commit")
        void deleteFile_whenDeferredDeletionFails_shouldNotThrow() throws IOException {
            blockFileWithNonEmptyDirectory();

            service.deleteFile(document);

            assertThatCode(StorageServiceTest.this::commit).doesNotThrowAnyException();
            assertThat(expectedFile().resolve("child.txt")).exists();
        }
    }
}

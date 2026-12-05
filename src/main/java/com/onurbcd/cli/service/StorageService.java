package com.onurbcd.cli.service;

import com.onurbcd.cli.config.property.AdminProperties;
import com.onurbcd.cli.enums.ErrorCode;
import com.onurbcd.cli.exception.ApiException;
import com.onurbcd.cli.param.MultipartFile;
import com.onurbcd.cli.persistency.entity.Document;
import com.onurbcd.cli.validator.Action;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
@Slf4j
public class StorageService {

    private final AdminProperties config;

    public void saveFile(Document document, MultipartFile multipartFile) {
        try (var inputStream = multipartFile.getInputStream()) {
            var storagePath = getStoragePath(document);
            var filePath = getFilePath(storagePath, document);
            Action.checkIf(Files.notExists(filePath)).orElseThrow(ErrorCode.FILE_ALREADY_EXISTS, filePath.toString());
            Files.createDirectories(storagePath);
            removeOnRollback(filePath);
            Files.copy(inputStream, filePath);
        } catch (IOException e) {
            log.error("Storage File Save", e);
            throw new ApiException(ErrorCode.STORAGE_FILE_SAVE, e);
        }
    }

    /**
     * Deletes the stored file. Inside a transaction the deletion is deferred until after the commit, so a rollback
     * never loses a file whose database row still exists.
     */
    public void deleteFile(Document document) {
        var filePath = getFilePath(document);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        deleteQuietly(filePath);
                    } catch (ApiException e) {
                        log.error("Storage File Delete after commit failed: {}", filePath, e);
                    }
                }
            });
            return;
        }

        deleteQuietly(filePath);
    }

    private void deleteQuietly(Path filePath) {
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.error("Storage File Delete", e);
            throw new ApiException(ErrorCode.STORAGE_FILE_DELETE, e);
        }
    }

    /** Removes the file written in this transaction unless the transaction commits (no orphan files). */
    private void removeOnRollback(Path filePath) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    return;
                }

                try {
                    Files.deleteIfExists(filePath);
                } catch (IOException e) {
                    log.error("Storage File cleanup after rollback failed: {}", filePath, e);
                }
            }
        });
    }

    private Path getFilePath(Document document) {
        return getFilePath(getStoragePath(document), document);
    }

    private Path getStoragePath(Document document) {
        var basePath = Path.of(config.getStoragePath()).toAbsolutePath().normalize();
        var storagePath = basePath.resolve(document.getPath()).normalize();
        Action.checkIf(storagePath.startsWith(basePath))
                .orElseThrow(ErrorCode.PATH_OUTSIDE_STORAGE, document.getPath());
        return storagePath;
    }

    private Path getFilePath(Path storagePath, Document document) {
        var extension = StringUtils.getFilenameExtension(document.getName());
        var fileName = document.getHash() + "." + extension;
        return storagePath.resolve(fileName);
    }
}

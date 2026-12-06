package com.indigenouscraft.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

final class ImageUploadRollback {

    private static final Logger log = LoggerFactory.getLogger(ImageUploadRollback.class);

    private ImageUploadRollback() {
    }

    static void deleteOnRollback(ImageStorageService storage, String storageKey) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        storage.delete(storageKey);
                    } catch (RuntimeException failure) {
                        log.warn("Could not delete uploaded image {} after rollback", storageKey, failure);
                    }
                }
            }
        });
    }
}

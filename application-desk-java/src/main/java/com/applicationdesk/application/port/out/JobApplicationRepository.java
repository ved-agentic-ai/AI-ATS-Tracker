package com.applicationdesk.application.port.out;

import com.applicationdesk.domain.model.JobApplication;
import java.util.List;
import java.util.Optional;

/**
 * Repository for the {@link JobApplication} aggregate. {@link #save} uses optimistic locking: a stale
 * {@code version} raises {@link ConcurrentModificationException} instead of silently overwriting newer work.
 */
public interface JobApplicationRepository {
    Optional<JobApplication> find(String ownerId, String id);

    /** Newest first. */
    List<JobApplication> findAll(String ownerId);

    JobApplication save(JobApplication application);

    boolean delete(String ownerId, String id);

    class ConcurrentModificationException extends RuntimeException {
        public ConcurrentModificationException(String id) {
            super("Application " + id + " was changed by someone else; reload and try again");
        }
    }
}

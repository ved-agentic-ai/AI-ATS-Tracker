package com.applicationdesk.application.port.out;

import com.applicationdesk.domain.model.UserDocument;
import java.util.List;

/** Storage of the browser app's documents, always scoped by owner (NFR-PRIV-02). */
public interface UserDocumentRepository {

    List<UserDocument> findAll(String ownerId);

    /** Insert or replace (the app writes whole documents, last write wins, as with the artifact database). */
    void save(String ownerId, UserDocument document);

    /** @return false when there was nothing to delete */
    boolean delete(String ownerId, String id);

    long count(String ownerId);
}

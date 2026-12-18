package com.applicationdesk.application.service;

import com.applicationdesk.application.port.in.NotFoundException;
import com.applicationdesk.application.port.in.UserDocumentsUseCase;
import com.applicationdesk.application.port.out.CurrentUser;
import com.applicationdesk.application.port.out.UserDocumentRepository;
import com.applicationdesk.domain.model.UserDocument;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;

/**
 * Validates and stores the browser app's documents. The checks are the ones a public endpoint needs: every document
 * must be a JSON object within the size limit, ids must be well formed, and one user cannot fill the database
 * (quota). Ownership comes from {@link CurrentUser}, never from the request.
 */
public class UserDocumentService implements UserDocumentsUseCase {

    /** Documents per user. The app keeps one per application plus a few settings; 5,000 is years of job hunting. */
    static final int MAX_DOCUMENTS = 5_000;

    private final UserDocumentRepository repo;
    private final CurrentUser user;
    private final ObjectMapper mapper;
    private final Clock clock;

    public UserDocumentService(UserDocumentRepository repo, CurrentUser user, ObjectMapper mapper, Clock clock) {
        this.repo = repo;
        this.user = user;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public List<UserDocument> list() {
        return repo.findAll(user.id());
    }

    @Override
    public UserDocument put(String id, String json) {
        if (json == null || json.getBytes(StandardCharsets.UTF_8).length > UserDocument.MAX_BYTES) {
            throw new IllegalArgumentException("A document can be at most 1 MB");
        }
        JsonNode node;
        try {
            node = mapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("A document must be valid JSON");
        }
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException("A document must be a JSON object");
        }
        String owner = user.id();
        UserDocument doc = new UserDocument(id, node.toString(), clock.instant()); // validates the id
        if (repo.count(owner) >= MAX_DOCUMENTS && repo.findAll(owner).stream().noneMatch(d -> d.id().equals(id))) {
            throw new IllegalStateException("Storage is full (" + MAX_DOCUMENTS + " documents). Delete old applications first.");
        }
        repo.save(owner, doc);
        return doc;
    }

    @Override
    public void delete(String id) {
        if (!repo.delete(user.id(), id)) {
            throw new NotFoundException("Document", id);
        }
    }
}

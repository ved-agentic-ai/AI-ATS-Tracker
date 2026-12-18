-- Phase 3: the browser app's own documents when the service serves it (profile, preferences, one per application).
-- Stored as the app wrote them; owner_id comes from the signed-in user (Cognito subject), never from the request.
CREATE TABLE user_document (
    owner_id    VARCHAR(120)  NOT NULL,
    doc_id      VARCHAR(120)  NOT NULL,
    json        TEXT          NOT NULL,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (owner_id, doc_id)
);

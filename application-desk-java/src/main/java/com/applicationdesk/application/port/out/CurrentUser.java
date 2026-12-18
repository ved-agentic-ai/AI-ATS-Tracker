package com.applicationdesk.application.port.out;

/**
 * Who is calling. Locally a fixed single user; in AWS the subject of the Amazon Cognito JWT. Every repository
 * call is scoped by this id, so one user can never read another user's data (NFR-PRIV-02).
 */
public interface CurrentUser {
    String id();
}

package com.applicationdesk.application.port.in;

/** The requested document does not exist for the current user (part of the use-case contract; mapped to HTTP 404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String what, String id) {
        super(what + " " + id + " not found");
    }
}

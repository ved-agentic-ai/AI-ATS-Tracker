package com.applicationdesk.application.port.out;

/** Creates ids such as {@code job-lq3k9x2a7f}. A port so tests can use predictable ids. */
public interface IdGenerator {
    String newId(String prefix);
}

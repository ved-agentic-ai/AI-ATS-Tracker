package com.applicationdesk.adapter.out.llm;

import java.util.List;

/** Test access to the package-private environment-injected overload. */
public final class ClaudeCodeLocatorAccess {
    private ClaudeCodeLocatorAccess() {
    }

    public static List<String> command(String configured, ClaudeCodeLocator.Env env) {
        return ClaudeCodeLocator.command(configured, env);
    }
}

package com.applicationdesk.domain.model;

import java.util.List;

/** A selected project on the CV (not to be confused with {@link ProjectNote}, the knowledge-base entry). */
public record ProjectEntry(String name, String client, String tech, List<String> bullets) {
    public ProjectEntry {
        name = Lists.text(name);
        client = Lists.text(client);
        tech = Lists.text(tech);
        bullets = Lists.copy(bullets);
    }

    public ProjectEntry withBullets(List<String> newBullets) {
        return new ProjectEntry(name, client, tech, newBullets);
    }
}

package com.applicationdesk.domain.model;

import java.util.List;

/** Optional "live projects" block (things the candidate runs publicly). */
public record LiveProjects(String title, String intro, String tech, List<String> links) {
    public LiveProjects {
        title = Lists.text(title);
        intro = Lists.text(intro);
        tech = Lists.text(tech);
        links = Lists.copy(links);
    }
}

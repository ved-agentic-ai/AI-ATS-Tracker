package com.applicationdesk.domain.model;

/** A skills row, e.g. {@code Cloud: AWS, Docker}. {@code items} is free text as typed by the candidate. */
public record SkillGroup(String category, String items) {
    public SkillGroup {
        category = Lists.text(category);
        items = Lists.text(items);
    }
}

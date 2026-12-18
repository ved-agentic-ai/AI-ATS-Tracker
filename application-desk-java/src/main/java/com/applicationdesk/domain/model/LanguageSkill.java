package com.applicationdesk.domain.model;

public record LanguageSkill(String name, String level) {
    public LanguageSkill {
        name = Lists.text(name);
        level = Lists.text(level);
    }
}

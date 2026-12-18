package com.applicationdesk.domain.model;

public record Education(String degree, String school) {
    public Education {
        degree = Lists.text(degree);
        school = Lists.text(school);
    }
}

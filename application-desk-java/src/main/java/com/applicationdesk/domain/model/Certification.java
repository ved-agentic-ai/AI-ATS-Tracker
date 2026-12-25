package com.applicationdesk.domain.model;

public record Certification(String name, String issuer, String date) {
    public Certification {
        name = Lists.text(name);
        issuer = Lists.text(issuer);
        date = Lists.text(date);
    }
}

package com.applicationdesk.domain.model;

import java.util.List;

/**
 * A CV: the master CV and every tailored CV share this shape ({@code specs/schemas/ai/cv.schema.json}).
 *
 * <p>Immutable. "Changing" a CV means creating a new one with the {@code with...} methods, which makes
 * undo, before/after scoring and audit trails trivial and thread-safe.
 */
public record Cv(String name, String title, List<Contact> contacts, String summary, List<Experience> experience,
                 LiveProjects liveProjects, List<ProjectEntry> projects, List<SkillGroup> skills,
                 List<Certification> certifications, List<Education> education, List<LanguageSkill> languages) {

    public Cv {
        name = Lists.text(name);
        title = Lists.text(title);
        contacts = Lists.copy(contacts);
        summary = Lists.text(summary);
        experience = Lists.copy(experience);
        projects = Lists.copy(projects);
        skills = Lists.copy(skills);
        certifications = Lists.copy(certifications);
        education = Lists.copy(education);
        languages = Lists.copy(languages);
        // liveProjects stays nullable on purpose: "no live projects block" is meaningful.
    }

    /** The empty CV a new candidate starts with (same default contacts as the browser app). */
    public static Cv empty() {
        return new Cv("", "", List.of(new Contact("Email", ""), new Contact("Phone", ""), new Contact("Location", ""),
                new Contact("LinkedIn", "")), "", List.of(), null, List.of(), List.of(), List.of(), List.of(), List.of());
    }

    public Cv withTitle(String t) {
        return new Cv(name, t, contacts, summary, experience, liveProjects, projects, skills, certifications, education, languages);
    }

    public Cv withSummary(String s) {
        return new Cv(name, title, contacts, s, experience, liveProjects, projects, skills, certifications, education, languages);
    }

    public Cv withExperience(List<Experience> e) {
        return new Cv(name, title, contacts, summary, e, liveProjects, projects, skills, certifications, education, languages);
    }

    public Cv withProjects(List<ProjectEntry> p) {
        return new Cv(name, title, contacts, summary, experience, liveProjects, p, skills, certifications, education, languages);
    }

    public Cv withSkills(List<SkillGroup> s) {
        return new Cv(name, title, contacts, summary, experience, liveProjects, projects, s, certifications, education, languages);
    }
}

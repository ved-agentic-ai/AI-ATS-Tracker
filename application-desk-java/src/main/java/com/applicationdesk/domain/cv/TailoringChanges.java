package com.applicationdesk.domain.cv;

import java.util.List;

/**
 * What the model may change when tailoring a CV (contract {@code cv-tailor.schema.json}).
 * Indexes point into the master CV's experience and projects. Anything else in the model's answer is ignored.
 */
public record TailoringChanges(String title, String summary, List<IndexedBullets> experience,
                               List<IndexedBullets> projects, List<Integer> projectOrder, List<String> skillsOrder) {

    public TailoringChanges {
        experience = experience == null ? List.of() : List.copyOf(experience);
        projects = projects == null ? List.of() : List.copyOf(projects);
        // projectOrder / skillsOrder stay null when absent: "absent" means "keep the order", [] means "reorder by nothing".
    }

    /** New bullets for the entry at index {@code i}. */
    public record IndexedBullets(Integer i, List<String> bullets) {
    }
}

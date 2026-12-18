package com.applicationdesk.domain.cv;

import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.model.Experience;
import com.applicationdesk.domain.model.ProjectEntry;
import com.applicationdesk.domain.model.SkillGroup;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Applies a model's tailoring answer to the master CV (DOMAIN_RULES §2, port of {@code mergeCV}).
 *
 * <p>This class is the second layer of the truth guardrails (ADR-0007): even if a model ignored the prompt and
 * invented an employer, it could not get it onto the CV, because only these fields are ever copied:
 * title, summary, bullets of existing entries (by index), project order and skill-category order.
 * Employers, roles, dates, contacts, certifications, education and languages are never touched.
 */
public final class CvMerger {

    public Cv merge(Cv base, TailoringChanges changes) {
        Objects.requireNonNull(base, "base");
        if (changes == null) {
            return base;
        }
        Cv out = base;
        if (hasText(changes.title())) {
            out = out.withTitle(changes.title().trim());
        }
        if (hasText(changes.summary())) {
            out = out.withSummary(changes.summary().trim());
        }

        // Bullets: only for indexes that exist, only with a non-empty list; blank bullets removed.
        List<Experience> exp = new ArrayList<>(out.experience());
        for (var x : changes.experience()) {
            if (x != null && validIndex(x.i(), exp.size()) && x.bullets() != null && !x.bullets().isEmpty()) {
                exp.set(x.i(), exp.get(x.i()).withBullets(clean(x.bullets())));
            }
        }
        List<ProjectEntry> proj = new ArrayList<>(out.projects());
        for (var x : changes.projects()) {
            if (x != null && validIndex(x.i(), proj.size()) && x.bullets() != null && !x.bullets().isEmpty()) {
                proj.set(x.i(), proj.get(x.i()).withBullets(clean(x.bullets())));
            }
        }

        // Project order: valid, unique indexes first, the rest keep their relative order at the end.
        if (changes.projectOrder() != null) {
            Set<Integer> seen = new LinkedHashSet<>();
            List<ProjectEntry> ordered = new ArrayList<>();
            for (Integer i : changes.projectOrder()) {
                if (validIndex(i, proj.size()) && seen.add(i)) {
                    ordered.add(proj.get(i));
                }
            }
            for (int i = 0; i < proj.size(); i++) {
                if (!seen.contains(i)) {
                    ordered.add(proj.get(i));
                }
            }
            proj = ordered;
        }

        // Skill categories: sorted by the listed names (case-insensitive), unlisted ones last, stable otherwise.
        List<SkillGroup> skills = new ArrayList<>(out.skills());
        if (changes.skillsOrder() != null) {
            List<String> names = changes.skillsOrder().stream().map(s -> String.valueOf(s).toLowerCase(Locale.ROOT)).toList();
            skills.sort((a, b) -> rank(names, a.category()) - rank(names, b.category()));
        }
        return out.withExperience(exp).withProjects(proj).withSkills(skills);
    }

    private static int rank(List<String> names, String category) {
        int i = names.indexOf(String.valueOf(category).toLowerCase(Locale.ROOT));
        return i < 0 ? 999 : i;
    }

    private static boolean validIndex(Integer i, int size) {
        return i != null && i >= 0 && i < size;
    }

    private static List<String> clean(List<String> bullets) {
        return bullets.stream().filter(Objects::nonNull).map(String::valueOf).filter(b -> !b.isBlank()).toList();
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}

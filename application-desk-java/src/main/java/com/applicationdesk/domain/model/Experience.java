package com.applicationdesk.domain.model;

import java.util.List;

/**
 * One job in the work history. {@code bullets} may contain {@code **bold**} lead-ins.
 * Employer, role and dates are facts: the tailoring step may only rewrite {@code bullets} (see CvMerger).
 */
public record Experience(String role, String company, String dates, String location, String blurb, List<String> bullets) {
    public Experience {
        role = Lists.text(role);
        company = Lists.text(company);
        dates = Lists.text(dates);
        location = Lists.text(location);
        blurb = Lists.text(blurb);
        bullets = Lists.copy(bullets);
    }

    public Experience withBullets(List<String> newBullets) {
        return new Experience(role, company, dates, location, blurb, newBullets);
    }
}

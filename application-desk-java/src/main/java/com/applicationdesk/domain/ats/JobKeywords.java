package com.applicationdesk.domain.ats;

import java.util.List;

/** Keywords extracted from a posting: vocabulary hard skills, soft skills and frequent general terms. */
public record JobKeywords(List<String> hardSkills, List<String> softSkills, List<String> generalKeywords) {
}

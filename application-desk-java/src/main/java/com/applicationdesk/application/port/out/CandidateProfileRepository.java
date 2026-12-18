package com.applicationdesk.application.port.out;

import com.applicationdesk.domain.model.CandidateProfile;
import java.util.Optional;

public interface CandidateProfileRepository {
    Optional<CandidateProfile> find(String ownerId);

    CandidateProfile save(CandidateProfile profile);
}

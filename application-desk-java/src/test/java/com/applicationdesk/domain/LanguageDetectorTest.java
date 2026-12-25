package com.applicationdesk.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.applicationdesk.domain.lang.LanguageDetector;
import org.junit.jupiter.api.Test;

class LanguageDetectorTest {
    private final LanguageDetector d = new LanguageDetector();

    @Test
    void englishVsSwedish() {
        assertTrue(d.looksEnglish("We are looking for a Senior Java Developer to join our team and work with the cloud and our customers."));
        assertFalse(d.looksEnglish("Vi söker en Senior Javautvecklare till vårt team i Stockholm. Du kommer att arbeta med Java och Spring Boot."));
        assertTrue(d.looksEnglish("Kort text"), "under 15 words counts as English");
    }
}

package com.applicationdesk.parity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.applicationdesk.domain.ats.AtsEngine;
import com.applicationdesk.domain.ats.AtsResult;
import com.applicationdesk.domain.ats.JobKeywords;
import com.applicationdesk.domain.model.Cv;
import com.applicationdesk.domain.text.CvTextRenderer;
import com.applicationdesk.support.TestResources;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The Java ATS engine must give exactly the scores of the browser app's JavaScript engine (the reference
 * implementation) on the labelled eval postings (English, Swedish, Finnish, Norwegian) and three documents.
 * Golden data: {@code src/test/resources/parity/ats-golden.json}, recorded by {@code scripts/record-parity-golden.mjs}.
 */
class AtsEngineParityTest {

    private final AtsEngine engine = new AtsEngine();
    private final JsonNode golden = TestResources.json(TestResources.text("parity/ats-golden.json"));

    @Test
    @DisplayName("cvToText renders the reference candidate exactly like DESK.cvToText")
    void cvTextMatchesJavaScript() throws Exception {
        Cv cv = TestResources.MAPPER.treeToValue(TestResources.json(TestResources.text("parity/candidate.json")).get("cv"), Cv.class);
        assertEquals(golden.get("candidateCvText").asText(), CvTextRenderer.cvToText(cv));
    }

    @Test
    @DisplayName("keywords and all seven scores match the JavaScript engine on every case")
    void scoresMatchJavaScript() {
        for (JsonNode c : golden.get("cases")) {
            String label = c.get("case").asText() + "/" + c.get("doc").asText();
            JobKeywords kw = engine.extractJobKeywords(c.get("posting").asText());
            assertEquals(list(c.at("/keywords/hardSkills")), kw.hardSkills(), label + " hard skills");
            assertEquals(list(c.at("/keywords/softSkills")), kw.softSkills(), label + " soft skills");
            assertEquals(list(c.at("/keywords/generalKeywords")), kw.generalKeywords(), label + " general keywords");

            AtsResult a = engine.analyze(c.get("text").asText(), c.get("posting").asText()).orElseThrow();
            JsonNode r = c.get("result");
            assertEquals(r.get("overallScore").asInt(), a.overallScore(), label + " overall");
            assertEquals(r.get("keywordScore").asInt(), a.keywordScore(), label + " keyword");
            assertEquals(r.get("hardSkillsScore").asInt(), a.hardSkillsScore(), label + " hard");
            assertEquals(r.get("softSkillsScore").asInt(), a.softSkillsScore(), label + " soft");
            assertEquals(r.get("formatScore").asInt(), a.formatScore(), label + " format");
            assertEquals(r.get("marketScore").asInt(), a.marketScore(), label + " market");
            assertEquals(list(r.get("hardMiss")), a.hardMiss(), label + " hard missing");
            assertEquals(list(r.get("genMiss")), a.generalMiss(), label + " general missing");
        }
    }

    private static List<String> list(JsonNode arr) {
        List<String> out = new ArrayList<>();
        arr.forEach(x -> out.add(x.asText()));
        return out;
    }
}

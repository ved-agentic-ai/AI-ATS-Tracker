package com.applicationdesk.domain.ats;

import com.applicationdesk.domain.ats.AtsResult.Check;
import com.applicationdesk.domain.ats.AtsResult.CheckStatus;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Deterministic ATS (applicant tracking system) scoring, a faithful Java port of
 * {@code ApplicationDesk/src/domain/ats-engine.js} (rules in {@code specs/DOMAIN_RULES.md} §1).
 *
 * <h2>How the score works</h2>
 * <ol>
 *   <li><b>Extract keywords from the posting</b>: hard skills and soft skills from fixed vocabularies, matched as
 *       whole words, plus "general" terms that appear at least twice.</li>
 *   <li><b>Check which of them the document contains</b> and turn each group into a percentage.</li>
 *   <li><b>Add structure checks</b> (contact details, location, numbers, length) and a <b>Nordic market</b> check
 *       (language levels, location, a Nordic language the posting asks for).</li>
 *   <li><b>Weight them</b>: keyword 45 %, hard skills 25 %, format 15 %, market 15 %.</li>
 * </ol>
 *
 * <p>Why deterministic and local instead of asking the model: the score must be instant, free, explainable
 * ("Kafka is missing") and identical before and after an AI rewrite so that "before → after" is meaningful.
 *
 * <p>Thread-safe and stateless; compiled term patterns are cached.
 */
public final class AtsEngine {

    // English + Swedish + Finnish stop words: posting words that say nothing about the job.
    static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList((
            "a about above after again against all am an and any are as at be because been before being below between both but by can cannot could "
            + "did do does doing down during each few for from further had has have having he her here hers him his how i if in into is it its itself just "
            + "me more most my no nor not of off on once only or other our ours out over own same she should so some such than that the their theirs them "
            + "then there these they this those through to too under until up very was we were what when where which while who whom why will with would you "
            + "your yours role job looking ability work experience years year join team responsibilities requirements also well within across using strong "
            + "good great new including etc plus able must need needs want like make help "
            + "och att det som för med har är på av till vi du en ett om kommer inom samt eller kan din ditt dina våra vår vara hos oss dig ska bli mer "
            + "ja on että sekä tai ole olla kanssa myös meidän sinä jotka joka sinun meillä tässä työ työssä").split("\\s+")));

    static final List<String> HARD_SKILLS = List.of(
            "React", "TypeScript", "JavaScript", "Node.js", "Python", "Java", "C++", "C#", ".NET", "Go", "Golang", "Rust", "PHP", "Kotlin", "Swift", "Scala", "Ruby",
            "SQL", "PostgreSQL", "MySQL", "MongoDB", "Redis", "DynamoDB", "Elasticsearch", "Kafka", "Spark", "Airflow", "dbt", "Snowflake", "BigQuery",
            "GraphQL", "REST", "REST APIs", "AWS", "GCP", "Azure", "Docker", "Kubernetes", "Helm", "Terraform", "CI/CD", "Git", "GitHub", "GitHub Actions", "GitLab", "Jenkins",
            "Linux", "Prometheus", "Grafana", "ELK", "Microservices", "HTML", "CSS", "Tailwind CSS", "Redux", "Zustand", "Next.js", "Vue.js", "Angular", "Spring", "Django", "Flask",
            "Express", "Unit Testing", "Jest", "Cypress", "Playwright", "PyTest", "React Testing Library", "Jira", "Confluence", "Figma", "Mixpanel", "Amplitude",
            "A/B Testing", "WCAG", "Accessibility", "Web Vitals", "OAuth2", "BankID", "Power BI", "Tableau", "Excel", "Looker", "Salesforce", "SAP", "HubSpot",
            "Machine Learning", "Deep Learning", "NLP", "LLM", "PyTorch", "TensorFlow", "Pandas", "Data Analysis", "Data Modeling", "ETL", "Statistics",
            "Product Management", "Roadmapping", "Scrum", "Agile", "Kanban", "SAFe", "ITIL", "GDPR", "ISO 27001", "Fintech", "Payments", "Credit Risk", "AML", "KYC");

    static final List<String> SOFT_SKILLS = List.of(
            "Leadership", "Communication", "Problem Solving", "Cross-functional Collaboration", "Collaboration", "Mentorship", "Mentoring",
            "Strategic Thinking", "Adaptability", "Time Management", "Stakeholder Management", "Team Player", "Critical Thinking",
            "Self-motivated", "Customer Focus", "Ownership", "Attention to Detail", "Presentation Skills", "Negotiation");

    private static final Pattern NON_TOKEN = Pattern.compile("[^\\p{L}\\p{N}+#.\\s-]", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern WHITESPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final Pattern EDGE_PUNCT = Pattern.compile("^[.\\-]+|[.\\-]+$");
    private static final Pattern DIGITS = Pattern.compile("^\\d+$");
    private static final int CI = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern EMAIL = Pattern.compile("[\\w.%+-]+@[\\w.-]+\\.[a-z]{2,}", CI);
    private static final Pattern PHONE = Pattern.compile("(\\+?\\d{1,4}[\\s.-]?)?\\(?\\d{2,4}\\)?[\\s.-]?\\d{3,5}[\\s.-]?\\d{2,5}");
    private static final Pattern LOCATION = Pattern.compile(
            "stockholm|sweden|sverige|göteborg|gothenburg|malmö|uppsala|kista|helsinki|espoo|vantaa|tampere|turku|finland|suomi|oslo|norway|copenhagen|denmark|remote|\\beu\\b", CI);
    private static final Pattern METRICS = Pattern.compile(
            "(\\d+\\s?%|[$€£]\\s?\\d|\\d+\\s?(k|m)?\\+|\\d+\\s?(x|ms|users|customers|clients|people|engineers|sek|eur|million|projects))", CI);
    private static final Pattern LANGUAGES = Pattern.compile("swedish|english|finnish|svenska|engelska|suomi|englanti|ruotsi|language", CI);
    private static final Pattern NORDIC_IN_POSTING = Pattern.compile("swedish|svenska|finnish|suomi", CI);
    private static final Pattern NORDIC_IN_CV = Pattern.compile("swedish|svenska|finnish|suomi|ruotsi", CI);

    private final Map<String, Pattern> termCache = new ConcurrentHashMap<>();

    /**
     * Whole-word matcher that also works for {@code C++}, {@code C#}, {@code .NET}, {@code Node.js} and non-ASCII
     * letters. Very short terms ({@code Go}, {@code C#}) are case-sensitive so "go live" does not count as Go.
     */
    Pattern termPattern(String term) {
        return termCache.computeIfAbsent(term, t -> {
            boolean shortTerm = t.replaceAll("[^A-Za-z]", "").length() <= 2;
            String re = "(?<![\\p{L}\\p{N}+#.])" + Pattern.quote(t) + "(?![\\p{L}\\p{N}+#]|\\.[\\p{L}\\p{N}])";
            return Pattern.compile(re, shortTerm ? 0 : CI);
        });
    }

    boolean contains(String text, String term) {
        return termPattern(term).matcher(text).find();
    }

    /** Lower-case word tokens without stop words, pure numbers or one-letter words. */
    static List<String> tokenize(String text) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        String cleaned = NON_TOKEN.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ");
        List<String> out = new ArrayList<>();
        for (String w : WHITESPACE.split(cleaned)) {
            String t = EDGE_PUNCT.matcher(w).replaceAll("");
            if (t.length() > 1 && !STOP_WORDS.contains(t) && !DIGITS.matcher(t).matches()) {
                out.add(t);
            }
        }
        return out;
    }

    /** Step 1: what the posting asks for. */
    public JobKeywords extractJobKeywords(String posting) {
        if (posting == null || posting.isEmpty()) {
            return new JobKeywords(List.of(), List.of(), List.of());
        }
        List<String> hard = HARD_SKILLS.stream().filter(s -> contains(posting, s)).toList();
        // Drop a shorter term covered by a longer found one: "REST" when "REST APIs" is found, "Go" when "Golang".
        List<String> hardSkills = hard.stream().filter(s -> hard.stream().noneMatch(o -> !o.equals(s)
                && o.toLowerCase(Locale.ROOT).contains(s.toLowerCase(Locale.ROOT)) && contains(o, s))).toList();
        List<String> softSkills = SOFT_SKILLS.stream().filter(s -> contains(posting, s)).toList();

        Set<String> covered = new HashSet<>();
        hardSkills.forEach(s -> covered.addAll(tokenize(s)));
        softSkills.forEach(s -> covered.addAll(tokenize(s)));
        Map<String, Integer> freq = new LinkedHashMap<>(); // insertion order = first occurrence, like JS objects
        tokenize(posting).forEach(t -> freq.merge(t, 1, Integer::sum));
        List<String> general = freq.entrySet().stream()
                .filter(e -> e.getValue() >= 2 && e.getKey().length() > 3 && !covered.contains(e.getKey()))
                .sorted((a, b) -> b.getValue() - a.getValue()) // stable sort keeps first-occurrence order on ties
                .limit(15).map(Map.Entry::getKey).toList();
        return new JobKeywords(hardSkills, softSkills, general);
    }

    /**
     * Steps 2-4: score {@code documentText} against {@code posting}.
     *
     * @return empty when the posting is blank (nothing to score against)
     */
    public Optional<AtsResult> analyze(String documentText, String posting) {
        if (posting == null || posting.isBlank()) {
            return Optional.empty();
        }
        String text = documentText == null ? "" : documentText;
        JobKeywords kw = extractJobKeywords(posting);

        List<String> hardHit = new ArrayList<>(), hardMiss = new ArrayList<>();
        kw.hardSkills().forEach(k -> (contains(text, k) ? hardHit : hardMiss).add(k));
        List<String> softHit = new ArrayList<>(), softMiss = new ArrayList<>();
        kw.softSkills().forEach(k -> (contains(text, k) ? softHit : softMiss).add(k));
        String lower = text.toLowerCase(Locale.ROOT);
        List<String> genHit = new ArrayList<>(), genMiss = new ArrayList<>();
        kw.generalKeywords().forEach(w -> (lower.contains(w) ? genHit : genMiss).add(w));

        int hardScore = pct(hardHit.size(), kw.hardSkills().size(), 80);
        int softScore = pct(softHit.size(), kw.softSkills().size(), 75);
        int generalScore = pct(genHit.size(), kw.generalKeywords().size(), 70);
        int keywordScore = (int) Math.round(hardScore * 0.5 + generalScore * 0.3 + softScore * 0.2);

        // Format and structure: what a parser needs to index the document well.
        List<Check> checks = new ArrayList<>();
        int fmt = 100;
        boolean hasEmail = EMAIL.matcher(text).find();
        boolean hasPhone = PHONE.matcher(text).find();
        if (hasEmail && hasPhone) {
            checks.add(new Check(CheckStatus.PASS, "Contact details", "Email and phone number found."));
        } else {
            fmt -= 15;
            checks.add(new Check(CheckStatus.FAIL, "Contact details incomplete", "Put your email and phone number at the top of the resume."));
        }
        boolean hasLocation = LOCATION.matcher(text).find();
        if (hasLocation) {
            checks.add(new Check(CheckStatus.PASS, "Location", "Your location is stated."));
        } else {
            fmt -= 10;
            checks.add(new Check(CheckStatus.WARNING, "Location missing", "Add your city and country, or your work-permit status, so location filters don’t skip you."));
        }
        if (METRICS.matcher(text).find()) {
            checks.add(new Check(CheckStatus.PASS, "Measurable results", "Your bullet points include numbers or measurable outcomes."));
        } else {
            fmt -= 15;
            checks.add(new Check(CheckStatus.WARNING, "No measurable results", "Where you can, add real numbers to your bullets: team size, users, time saved, percentages."));
        }
        long words = Arrays.stream(WHITESPACE.split(text)).filter(w -> !w.isEmpty()).count();
        if (words >= 150) {
            checks.add(new Check(CheckStatus.PASS, "Enough content", "About " + words + " words — enough for a scanner to index."));
        } else {
            fmt -= 20;
            checks.add(new Check(CheckStatus.FAIL, "Very short resume", "Only about " + words + " words. Expand your experience and skills."));
        }
        int formatScore = Math.max(30, fmt);

        // Nordic market fit: filters Nordic employers commonly apply.
        List<String> tips = new ArrayList<>();
        int market = 80;
        if (!LANGUAGES.matcher(text).find()) {
            market -= 15;
            tips.add("Nordic employers often filter on language. State your levels clearly, for example “English (fluent), Swedish (B1)”.");
        } else {
            tips.add("Language levels are listed. Keep them specific (fluent, professional, B1/C1).");
        }
        if (!hasLocation) {
            market -= 15;
            tips.add("If you’re applying from abroad, say “Willing to relocate” or state your EU citizenship or work permit near your name.");
        } else {
            tips.add("Location is stated, which helps local ATS filters.");
        }
        if (NORDIC_IN_POSTING.matcher(posting).find() && !NORDIC_IN_CV.matcher(text).find()) {
            market -= 10;
            tips.add("This posting mentions a Nordic language. If you have any level of it, add it to Languages.");
        }
        int marketScore = Math.max(30, market);

        int overall = (int) Math.round(keywordScore * 0.45 + hardScore * 0.25 + formatScore * 0.15 + marketScore * 0.15);
        return Optional.of(new AtsResult(overall, keywordScore, hardScore, softScore, generalScore, formatScore, marketScore,
                List.copyOf(hardHit), List.copyOf(hardMiss), List.copyOf(softHit), List.copyOf(softMiss),
                List.copyOf(genHit), List.copyOf(genMiss), List.copyOf(checks), List.copyOf(tips)));
    }

    private static int pct(int hit, int total, int dflt) {
        // Same floating-point order as the JS engine ((a / n) * 100) so results match to the integer.
        return total == 0 ? dflt : (int) Math.round(((double) hit / total) * 100);
    }
}

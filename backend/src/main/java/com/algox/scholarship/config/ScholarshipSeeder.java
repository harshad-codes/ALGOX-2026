package com.algox.scholarship.config;

import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.repository.ScholarshipRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds 12 illustrative Indian scholarship records on startup without creating duplicates.
 * Criteria and amounts are simplified demo data for hackathon demonstration only, not official scheme rules.
 */
@Component
public class ScholarshipSeeder implements CommandLineRunner {

    private final ScholarshipRepository scholarshipRepository;

    public ScholarshipSeeder(ScholarshipRepository scholarshipRepository) {
        this.scholarshipRepository = scholarshipRepository;
    }

    @Override
    public void run(String... args) {
        Set<String> existingNames = scholarshipRepository.findAll().stream()
                .map(Scholarship::getName)
                .filter(name -> name != null && !name.isBlank())
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<Scholarship> toInsert = buildIllustrativeScholarships().stream()
                .filter(s -> !existingNames.contains(s.getName().trim().toLowerCase(Locale.ROOT)))
                .toList();

        if (!toInsert.isEmpty()) {
            scholarshipRepository.saveAll(toInsert);
        }
    }

    private List<Scholarship> buildIllustrativeScholarships() {
        return List.of(
                new Scholarship(
                        "National Merit-cum-Means Illustrative Grant",
                        "Ministry of Education (Demo Scheme)",
                        50000.0,
                        LocalDate.of(2027, 1, 31),
                        75.0,
                        350000.0,
                        "ANY",
                        "ANY",
                        "ANY"
                ),
                new Scholarship(
                        "AICTE Pragati & Tech Excellence Demo Scholarship",
                        "All India Council for Technical Education (Demo)",
                        60000.0,
                        LocalDate.of(2027, 2, 15),
                        80.0,
                        800000.0,
                        "ANY",
                        "CSE",
                        "ANY"
                ),
                new Scholarship(
                        "Tamil Nadu First Graduate Illustrative Support",
                        "Directorate of Technical Education, TN (Demo)",
                        45000.0,
                        LocalDate.of(2027, 1, 25),
                        70.0,
                        250000.0,
                        "ANY",
                        "ANY",
                        "Tamil Nadu"
                ),
                new Scholarship(
                        "INSPIRE STEM Merit Illustrative Fellowship",
                        "Department of Science & Technology (Demo)",
                        80000.0,
                        LocalDate.of(2027, 3, 10),
                        90.0,
                        600000.0,
                        "ANY",
                        "B.Sc",
                        "ANY"
                ),
                new Scholarship(
                        "Post-Matric OBC Higher Studies Demo Grant",
                        "National Backward Classes Welfare Board (Demo)",
                        40000.0,
                        LocalDate.of(2027, 2, 28),
                        65.0,
                        250000.0,
                        "OBC",
                        "ANY",
                        "ANY"
                ),
                new Scholarship(
                        "Maharashtra Rajarshi Shahu Tech Illustrative Award",
                        "MahaDBT Higher Education Cell (Demo)",
                        55000.0,
                        LocalDate.of(2027, 2, 20),
                        72.0,
                        800000.0,
                        "OBC",
                        "B.Tech",
                        "Maharashtra"
                ),
                new Scholarship(
                        "Pradhan Mantri EWS Merit Illustrative Stipend",
                        "Central Higher Education Trust (Demo)",
                        35000.0,
                        LocalDate.of(2027, 3, 5),
                        70.0,
                        450000.0,
                        "EWS",
                        "ANY",
                        "ANY"
                ),
                new Scholarship(
                        "Post-Matric SC Empowerment Demo Scholarship",
                        "Ministry of Social Justice (Demo)",
                        65000.0,
                        LocalDate.of(2027, 3, 15),
                        60.0,
                        250000.0,
                        "SC",
                        "ANY",
                        "ANY"
                ),
                new Scholarship(
                        "National Fellowship for ST Medical Scholars (Demo)",
                        "Ministry of Tribal Affairs (Demo)",
                        120000.0,
                        LocalDate.of(2027, 4, 1),
                        65.0,
                        500000.0,
                        "ST",
                        "MBBS",
                        "ANY"
                ),
                new Scholarship(
                        "Karnataka Vidyasiri Engineering Illustrative Aid",
                        "Karnataka Backward Classes Welfare Dept (Demo)",
                        48000.0,
                        LocalDate.of(2027, 2, 10),
                        75.0,
                        350000.0,
                        "ANY",
                        "B.Tech",
                        "Karnataka"
                ),
                new Scholarship(
                        "Uttar Pradesh Kaushal Diploma Illustrative Grant",
                        "UP Skill & Technical Education Board (Demo)",
                        25000.0,
                        LocalDate.of(2027, 3, 25),
                        55.0,
                        200000.0,
                        "ANY",
                        "Diploma",
                        "Uttar Pradesh"
                ),
                new Scholarship(
                        "Kerala Vidyadhan Management Demo Award",
                        "Kerala State Education Foundation (Demo)",
                        70000.0,
                        LocalDate.of(2027, 4, 15),
                        82.0,
                        400000.0,
                        "GENERAL",
                        "MBA",
                        "Kerala"
                )
        );
    }
}

package com.algox.scholarship;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algox.scholarship.config.ScholarshipSeeder;
import com.algox.scholarship.dto.EligibilityResult;
import com.algox.scholarship.model.Profile;
import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.repository.ApplicationRepository;
import com.algox.scholarship.repository.ProfileRepository;
import com.algox.scholarship.repository.ScholarshipRepository;
import com.algox.scholarship.repository.UserRepository;
import com.algox.scholarship.service.EligibilityService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class ScholarshipEligibilityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private ScholarshipRepository scholarshipRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ScholarshipSeeder scholarshipSeeder;

    @Autowired
    private EligibilityService eligibilityService;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
        profileRepository.deleteAll();
        scholarshipRepository.deleteAll();
        userRepository.deleteAll();
        scholarshipSeeder.run();
    }

    @Test
    void seederPopulatesTwelveScholarshipsAndIsIdempotent() {
        assertEquals(12, scholarshipRepository.count());

        // Re-running seeder should not insert duplicates.
        scholarshipSeeder.run();
        assertEquals(12, scholarshipRepository.count());
    }

    @Test
    void getScholarshipsRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/scholarships"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void incompleteProfileIsNeverMarkedEligible() throws Exception {
        String token = registerAndLogin("Riya", "riya@example.com", "secret123");

        MvcResult result = mockMvc.perform(get("/api/scholarships")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(12)))
                .andReturn();

        JsonNode items = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode item : items) {
            assertFalse(item.get("eligible").asBoolean(), "Incomplete profile must not be eligible");
            assertTrue(item.get("reason").asText().contains("Incomplete profile"));
        }
    }

    @Test
    void eligibilityServiceReportsMissingProfileAndAllFailedConditions() {
        Scholarship strict = new Scholarship(
                "Strict Merit Grant",
                "Test Trust",
                50000.0,
                LocalDate.of(2027, 2, 1),
                85.0,
                250000.0,
                "OBC",
                "B.Tech",
                "Maharashtra"
        );

        EligibilityResult missingProfileResult = eligibilityService.evaluate(null, strict);
        assertFalse(missingProfileResult.eligible());
        assertTrue(missingProfileResult.reason().contains("not found"));

        // Partial profile missing state while failing course on a scholarship where state is ANY
        Scholarship openState = new Scholarship(
                "Open State Tech Grant",
                "Test Trust",
                30000.0,
                LocalDate.of(2027, 2, 1),
                70.0,
                500000.0,
                "ANY",
                "CSE",
                "ANY"
        );
        Profile partial = new Profile(1L, 90.0, 100000.0, "GENERAL", "B.Com", null);
        EligibilityResult partialResult = eligibilityService.evaluate(partial, openState);
        assertFalse(partialResult.eligible());
        assertTrue(partialResult.reason().contains("state"));
        assertTrue(partialResult.reason().contains("Course 'B.Com'"));

        // Complete profile failing all 5 conditions must report all 5 in reason
        Profile failingAll = new Profile(2L, 52.0, 950000.0, "GENERAL", "B.Com", "Delhi");
        EligibilityResult failAllResult = eligibilityService.evaluate(failingAll, strict);
        assertFalse(failAllResult.eligible());
        String reason = failAllResult.reason();
        assertTrue(reason.contains("Marks"));
        assertTrue(reason.contains("Family income"));
        assertTrue(reason.contains("Category"));
        assertTrue(reason.contains("Course"));
        assertTrue(reason.contains("State"));
    }

    @Test
    void eligibilityAndProfileValidationRespectExactBoundaryConditions() throws Exception {
        Scholarship exactBoundary = new Scholarship(
                "Boundary Merit Grant",
                "Test Trust",
                40000.0,
                LocalDate.of(2027, 2, 1),
                75.0,
                350000.0,
                "OBC",
                "B.Tech",
                "Tamil Nadu"
        );

        // Exact marks == minMarks and familyIncome == maxIncome (plus trimmed/case-insensitive text) -> eligible
        Profile exactMatch = new Profile(1L, 75.0, 350000.0, " obc ", "b.tech", " tamil nadu ");
        assertTrue(eligibilityService.evaluate(exactMatch, exactBoundary).eligible());

        // Just below minMarks -> ineligible
        Profile justBelowMarks = new Profile(1L, 74.99, 350000.0, "OBC", "B.Tech", "Tamil Nadu");
        EligibilityResult belowMarksResult = eligibilityService.evaluate(justBelowMarks, exactBoundary);
        assertFalse(belowMarksResult.eligible());
        assertTrue(belowMarksResult.reason().contains("Marks"));

        // Just above maxIncome -> ineligible
        Profile justAboveIncome = new Profile(1L, 75.0, 350000.01, "OBC", "B.Tech", "Tamil Nadu");
        EligibilityResult aboveIncomeResult = eligibilityService.evaluate(justAboveIncome, exactBoundary);
        assertFalse(aboveIncomeResult.eligible());
        assertTrue(aboveIncomeResult.reason().contains("Family income"));

        // Profile PUT endpoint accepts exact 0.0 / 100.0 bounds and rejects out-of-range values
        String token = registerAndLogin("Boundary Student", "boundary@example.com", "secret123");
        updateProfile(token, 0.0, 0.0, "GENERAL", "B.Tech", "Kerala");
        updateProfile(token, 100.0, 0.0, "GENERAL", "B.Tech", "Kerala");

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "marks", -0.01,
                                "familyIncome", 0.0,
                                "category", "GENERAL",
                                "course", "B.Tech",
                                "state", "Kerala"
                        ))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "marks", 100.01,
                                "familyIncome", 0.0,
                                "category", "GENERAL",
                                "course", "B.Tech",
                                "state", "Kerala"
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void seededDataCoversMultipleSomeAndNoEligibilityOutcomes() throws Exception {
        // Student A: eligible for 3 scholarships
        String tokenA = registerAndLogin("Aarav", "aarav@example.com", "secret123");
        updateProfile(tokenA, 88.0, 180000.0, "GENERAL", "CSE", "Tamil Nadu");

        JsonNode itemsA = fetchScholarships(tokenA);
        assertEquals(12, itemsA.size());
        long eligibleCountA = countEligible(itemsA);
        assertEquals(3, eligibleCountA);

        // Student B: eligible for 3 different scholarships (OBC + B.Tech + Maharashtra + National)
        String tokenB = registerAndLogin("Meera", "meera@example.com", "secret123");
        updateProfile(tokenB, 78.0, 240000.0, "OBC", "B.Tech", "Maharashtra");

        JsonNode itemsB = fetchScholarships(tokenB);
        assertEquals(12, itemsB.size());
        long eligibleCountB = countEligible(itemsB);
        assertEquals(3, eligibleCountB);

        // Student C: eligible for 0 scholarships, every item has a non-empty failure reason
        String tokenC = registerAndLogin("Kabir", "kabir@example.com", "secret123");
        updateProfile(tokenC, 52.0, 950000.0, "GENERAL", "B.Com", "Delhi");

        JsonNode itemsC = fetchScholarships(tokenC);
        assertEquals(12, itemsC.size());
        assertEquals(0, countEligible(itemsC));
        for (JsonNode item : itemsC) {
            assertFalse(item.get("reason").asText().isBlank());
        }
    }

    private String registerAndLogin(String name, String email, String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("token")
                .asText();
    }

    private void updateProfile(
            String token,
            double marks,
            double familyIncome,
            String category,
            String course,
            String state) throws Exception {
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "marks", marks,
                                "familyIncome", familyIncome,
                                "category", category,
                                "course", course,
                                "state", state
                        ))))
                .andExpect(status().isOk());
    }

    private JsonNode fetchScholarships(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/scholarships")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long countEligible(JsonNode items) {
        long count = 0;
        for (JsonNode item : items) {
            if (item.get("eligible").asBoolean()) {
                count++;
            }
        }
        return count;
    }
}

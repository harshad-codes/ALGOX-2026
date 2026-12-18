package com.algox.scholarship;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algox.scholarship.config.AdminSeeder;
import com.algox.scholarship.config.ScholarshipSeeder;
import com.algox.scholarship.model.Role;
import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.repository.ApplicationRepository;
import com.algox.scholarship.repository.ProfileRepository;
import com.algox.scholarship.repository.ScholarshipRepository;
import com.algox.scholarship.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class AdminApplicationTests {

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
    private AdminSeeder adminSeeder;

    @Autowired
    private ScholarshipSeeder scholarshipSeeder;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
        profileRepository.deleteAll();
        scholarshipRepository.deleteAll();
        userRepository.deleteAll();

        adminSeeder.run();
        scholarshipSeeder.run();
    }

    @Test
    void adminSeederIsIdempotentAndPublicRegistrationCannotGrantAdminRole() throws Exception {
        assertEquals(1, userRepository.findByRole(Role.ADMIN).size());

        adminSeeder.run();
        assertEquals(1, userRepository.findByRole(Role.ADMIN).size());

        // Public registration always assigns STUDENT even if an extra role field is sent.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Sneaky Student",
                                "email", "sneaky@example.com",
                                "password", "secret123",
                                "role", "ADMIN"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void seededAdminCanLogin() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", AdminSeeder.DEMO_ADMIN_EMAIL,
                                "password", AdminSeeder.DEMO_ADMIN_PASSWORD
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.name").value(AdminSeeder.DEMO_ADMIN_NAME));
    }

    @Test
    void unauthenticatedAndStudentUsersCannotAccessAdminEndpoints() throws Exception {
        String studentToken = registerAndLoginStudent("Ananya", "ananya@example.com", "secret123");
        Scholarship scholarship = scholarshipRepository.findAll().get(0);
        Long appId = submitStudentApplication(studentToken, scholarship.getId(), "/uploads/doc.pdf");

        // Unauthenticated
        mockMvc.perform(get("/api/admin/applications"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/admin/applications/" + appId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "APPROVED",
                                "remark", "Unauthorized attempt"
                        ))))
                .andExpect(status().isUnauthorized());

        // Student role forbidden
        mockMvc.perform(get("/api/admin/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/admin/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "APPROVED",
                                "remark", "Student self-approval"
                        ))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanViewApproveAndRejectApplications() throws Exception {
        String studentToken = registerAndLoginStudent("Aarav", "aarav.admin.test@example.com", "secret123");
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "marks", 88.5,
                                "familyIncome", 180000.0,
                                "category", "GENERAL",
                                "course", "CSE",
                                "state", "Tamil Nadu"
                        ))))
                .andExpect(status().isOk());

        Scholarship first = scholarshipRepository.findAll().get(0);
        Scholarship second = scholarshipRepository.findAll().get(1);

        Long appId1 = submitStudentApplication(studentToken, first.getId(), "/uploads/doc1.pdf");
        Long appId2 = submitStudentApplication(studentToken, second.getId(), "/uploads/doc2.pdf");

        String adminToken = loginAdmin();

        // Admin views all submitted applications with student, scholarship, amount, and date fields
        mockMvc.perform(get("/api/admin/applications")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].studentName").value("Aarav"))
                .andExpect(jsonPath("$[0].studentEmail").value("aarav.admin.test@example.com"))
                .andExpect(jsonPath("$[0].scholarshipName").isNotEmpty())
                .andExpect(jsonPath("$[0].amount").isNumber())
                .andExpect(jsonPath("$[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$[0].documentUrl").isNotEmpty())
                .andExpect(jsonPath("$[0].status").value("SUBMITTED"));

        // Approve first application
        mockMvc.perform(patch("/api/admin/applications/" + appId1 + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "APPROVED",
                                "remark", "Verified marksheet and income certificate."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appId1))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.remark").value("Verified marksheet and income certificate."));

        // Reject second application
        mockMvc.perform(patch("/api/admin/applications/" + appId2 + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "REJECTED",
                                "remark", "Course mismatch for this scheme."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appId2))
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.remark").value("Course mismatch for this scheme."));

        // Student sees updated statuses and remarks in My Applications
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.id == " + appId1 + ")].status").value("APPROVED"))
                .andExpect(jsonPath("$[?(@.id == " + appId1 + ")].remark").value("Verified marksheet and income certificate."))
                .andExpect(jsonPath("$[?(@.id == " + appId2 + ")].status").value("REJECTED"))
                .andExpect(jsonPath("$[?(@.id == " + appId2 + ")].remark").value("Course mismatch for this scheme."));

        // Admin listing also reflects persisted statuses and remarks
        mockMvc.perform(get("/api/admin/applications")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + appId1 + ")].status").value("APPROVED"))
                .andExpect(jsonPath("$[?(@.id == " + appId1 + ")].remark").value("Verified marksheet and income certificate."))
                .andExpect(jsonPath("$[?(@.id == " + appId2 + ")].status").value("REJECTED"))
                .andExpect(jsonPath("$[?(@.id == " + appId2 + ")].remark").value("Course mismatch for this scheme."));
    }

    @Test
    void invalidStatusAndNonexistentApplicationIdReturnProperErrors() throws Exception {
        String studentToken = registerAndLoginStudent("Vikram", "vikram@example.com", "secret123");
        Scholarship scholarship = scholarshipRepository.findAll().get(0);
        Long appId = submitStudentApplication(studentToken, scholarship.getId(), "/uploads/vikram.pdf");
        String adminToken = loginAdmin();

        // Unsupported status -> 400 Bad Request
        mockMvc.perform(patch("/api/admin/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "PENDING",
                                "remark", "Invalid decision"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").isNotEmpty());

        // Blank status -> 400 Bad Request
        mockMvc.perform(patch("/api/admin/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "",
                                "remark", "Blank decision"
                        ))))
                .andExpect(status().isBadRequest());

        // Non-numeric application ID -> 400 Bad Request
        mockMvc.perform(patch("/api/admin/applications/abc/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "APPROVED",
                                "remark", "Bad path id"
                        ))))
                .andExpect(status().isBadRequest());

        // Overlong remark (>1000 chars) -> 400 Bad Request
        mockMvc.perform(patch("/api/admin/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "approved",
                                "remark", "r".repeat(1001)
                        ))))
                .andExpect(status().isBadRequest());

        // Nonexistent application ID -> 404 Not Found
        mockMvc.perform(patch("/api/admin/applications/999999/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "APPROVED",
                                "remark", "Missing app"
                        ))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Application not found"));

        // Lowercase decision status normalizes cleanly to APPROVED
        mockMvc.perform(patch("/api/admin/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", " approved ",
                                "remark", "Normalized"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    private String loginAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", AdminSeeder.DEMO_ADMIN_EMAIL,
                                "password", AdminSeeder.DEMO_ADMIN_PASSWORD
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private String registerAndLoginStudent(String name, String email, String password) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isCreated());

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private Long submitStudentApplication(String studentToken, Long scholarshipId, String documentUrl)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", scholarshipId,
                                "documentUrl", documentUrl
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}

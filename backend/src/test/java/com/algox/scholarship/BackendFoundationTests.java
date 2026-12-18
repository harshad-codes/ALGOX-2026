package com.algox.scholarship;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algox.scholarship.model.Role;
import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.model.User;
import com.algox.scholarship.repository.ApplicationRepository;
import com.algox.scholarship.repository.ProfileRepository;
import com.algox.scholarship.repository.ScholarshipRepository;
import com.algox.scholarship.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class BackendFoundationTests {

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

    private Scholarship scholarshipOne;
    private Scholarship scholarshipTwo;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
        profileRepository.deleteAll();
        scholarshipRepository.deleteAll();
        userRepository.deleteAll();

        scholarshipOne = scholarshipRepository.save(new Scholarship(
                "Merit Excellence Award",
                "AlgoX Foundation",
                50000.0,
                LocalDate.now().plusDays(30),
                75.0,
                500000.0,
                "ALL",
                "B.Tech",
                "ALL"
        ));

        scholarshipTwo = scholarshipRepository.save(new Scholarship(
                "State Engineering Grant",
                "State Dept",
                30000.0,
                LocalDate.now().plusDays(45),
                60.0,
                300000.0,
                "OBC",
                "B.Tech",
                "Tamil Nadu"
        ));
    }

    @Test
    void registrationAndLoginValidateCredentialsHashPasswordsAndRejectDuplicates() throws Exception {
        // Attempt to pass ADMIN role during public registration must still create STUDENT
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Asha",
                                "email", "asha@example.com",
                                "password", "secret123",
                                "role", "ADMIN"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.email").value("asha@example.com"));

        User stored = userRepository.findByEmail("asha@example.com").orElseThrow();
        assertEquals(Role.STUDENT, stored.getRole());
        assertNotEquals("secret123", stored.getPasswordHash());
        assertTrue(BCrypt.checkpw("secret123", stored.getPasswordHash()));

        // Case-insensitive duplicate email returns 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Asha Two",
                                "email", "ASHA@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isConflict());

        // Validation failure returns 400 Bad Request
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "",
                                "email", "not-an-email",
                                "password", "123"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.details.name").exists())
                .andExpect(jsonPath("$.details.email").exists())
                .andExpect(jsonPath("$.details.password").exists());

        // Wrong password returns 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "asha@example.com",
                                "password", "wrongpass"
                        ))))
                .andExpect(status().isUnauthorized());

        // Wrong HTTP method returns 405 (not 500)
        mockMvc.perform(get("/api/auth/login"))
                .andExpect(status().isMethodNotAllowed());

        // Valid login returns UUID token and user metadata
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "ASHA@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.name").value("Asha"))
                .andExpect(jsonPath("$.userId").value(stored.getId()));
    }

    @Test
    void profileCreationAndUpdatingWorkAndValidateInputs() throws Exception {
        String token = registerAndLogin("Student One", "student1@example.com", "secret123");

        // Profile initialized automatically on registration
        mockMvc.perform(get("/api/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").isNumber())
                .andExpect(jsonPath("$.marks").value(nullValue()));

        // Invalid profile input rejected with 400
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "marks", 120.0,
                                "familyIncome", -500.0,
                                "category", "",
                                "course", "B.Tech",
                                "state", "Tamil Nadu"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.marks").exists())
                .andExpect(jsonPath("$.details.familyIncome").exists())
                .andExpect(jsonPath("$.details.category").exists());

        // Valid update persists across subsequent GET
        mockMvc.perform(put("/api/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "marks", 91.5,
                                "familyIncome", 240000.0,
                                "category", "OBC",
                                "course", "B.Tech",
                                "state", "Tamil Nadu"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marks").value(91.5))
                .andExpect(jsonPath("$.familyIncome").value(240000.0))
                .andExpect(jsonPath("$.category").value("OBC"));

        mockMvc.perform(get("/api/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.course").value("B.Tech"))
                .andExpect(jsonPath("$.state").value("Tamil Nadu"));
    }

    @Test
    void documentUploadValidatesFilesGeneratesUuidNamesAndServesUploadedContent() throws Exception {
        String token = registerAndLogin("Doc User", "doc@example.com", "secret123");

        // Non-multipart request returns 415 Unsupported Media Type (not 500)
        mockMvc.perform(post("/api/documents")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnsupportedMediaType());

        // Empty file rejected
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);
        mockMvc.perform(multipart("/api/documents")
                        .file(emptyFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Unsupported file type rejected
        MockMultipartFile badFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "bad".getBytes());
        mockMvc.perform(multipart("/api/documents")
                        .file(badFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Spoofed extension/MIME mismatch rejected
        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "fake.pdf", "image/png", "not-a-pdf".getBytes());
        mockMvc.perform(multipart("/api/documents")
                        .file(spoofed)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Path segment with dot in folder and no extension rejected
        MockMultipartFile noExt = new MockMultipartFile(
                "file", "dir.with.dot/noext", "application/pdf", "data".getBytes());
        mockMvc.perform(multipart("/api/documents")
                        .file(noExt)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        // Oversized (>5MB) file rejected with 413
        byte[] oversizedBytes = new byte[5 * 1024 * 1024 + 1024];
        MockMultipartFile oversized = new MockMultipartFile(
                "file", "big.pdf", "application/pdf", oversizedBytes);
        mockMvc.perform(multipart("/api/documents")
                        .file(oversized)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isPayloadTooLarge());

        // Valid PDF (even with MIME parameters) succeeds and is retrievable without auth
        byte[] pdfBytes = "%PDF-1.4 valid content".getBytes();
        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "../../marksheet.PDF", "application/pdf; charset=binary", pdfBytes);
        MvcResult uploadResult = mockMvc.perform(multipart("/api/documents")
                        .file(pdfFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentUrl", containsString("/uploads/")))
                .andExpect(jsonPath("$.documentUrl", containsString(".pdf")))
                .andExpect(jsonPath("$.documentUrl", not(containsString("marksheet"))))
                .andReturn();

        String documentUrl = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .get("documentUrl").asText();
        String uploadPath = URI.create(documentUrl).getPath();

        mockMvc.perform(get(uploadPath))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pdfBytes));

        // Valid PNG and JPG succeed
        MockMultipartFile pngFile = new MockMultipartFile(
                "file", "income.png", "image/png", "png-bytes".getBytes());
        mockMvc.perform(multipart("/api/documents")
                        .file(pngFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentUrl", containsString(".png")));

        MockMultipartFile jpgFile = new MockMultipartFile(
                "file", "idcard.jpg", "image/jpeg", "jpg-bytes".getBytes());
        mockMvc.perform(multipart("/api/documents")
                        .file(jpgFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentUrl", containsString(".jpg")));
    }

    @Test
    void applicationSubmissionAndHistoryAreIsolatedPerStudent() throws Exception {
        String tokenA = registerAndLogin("Student A", "a@example.com", "secret123");
        String tokenB = registerAndLogin("Student B", "b@example.com", "secret123");

        // Missing scholarship returns 404
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", 999999,
                                "documentUrl", "http://localhost:8080/uploads/doc.pdf"
                        ))))
                .andExpect(status().isNotFound());

        // Blank documentUrl returns 400
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", scholarshipOne.getId(),
                                "documentUrl", "   "
                        ))))
                .andExpect(status().isBadRequest());

        // Student A submits for scholarshipOne
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", scholarshipOne.getId(),
                                "documentUrl", "http://localhost:8080/uploads/a.pdf"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.scholarshipName").value("Merit Excellence Award"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        // Student A can submit for a different scholarship (scholarshipTwo)
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", scholarshipTwo.getId(),
                                "documentUrl", "http://localhost:8080/uploads/a-second.pdf"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // Duplicate submission by Student A for scholarshipOne returns 409
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", scholarshipOne.getId(),
                                "documentUrl", "http://localhost:8080/uploads/a2.pdf"
                        ))))
                .andExpect(status().isConflict());

        // Student B submits for scholarshipTwo
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", scholarshipTwo.getId(),
                                "documentUrl", "http://localhost:8080/uploads/b.pdf"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // Student A only sees Student A's 2 applications
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.scholarshipId == " + scholarshipOne.getId() + ")].scholarshipName")
                        .value("Merit Excellence Award"))
                .andExpect(jsonPath("$[?(@.scholarshipId == " + scholarshipOne.getId() + ")].status")
                        .value("SUBMITTED"))
                .andExpect(jsonPath("$[0].remark").value(nullValue()));

        // Student B only sees Student B's application
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].scholarshipName").value("State Engineering Grant"));
    }

    @Test
    void unauthorizedAndForbiddenRequestsAreBlockedWithCorsHeaders() throws Exception {
        String studentToken = registerAndLogin("Student", "student@example.com", "secret123");

        // Missing token on all protected endpoints -> 401 with CORS header
        mockMvc.perform(get("/api/profile").header("Origin", "http://localhost:5173"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mockMvc.perform(put("/api/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(multipart("/api/documents")
                        .file(new MockMultipartFile("file", "a.pdf", "application/pdf", "x".getBytes())))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/applications"))
                .andExpect(status().isUnauthorized());

        // Invalid / malformed tokens -> 401
        mockMvc.perform(get("/api/profile")
                        .header("Authorization", "Token " + studentToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/profile")
                        .header("Authorization", "Bearer not-a-valid-token"))
                .andExpect(status().isUnauthorized());

        // Student token blocked from admin endpoints -> 403 Forbidden
        mockMvc.perform(get("/api/admin/applications")
                        .header("Origin", "http://localhost:5173")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(jsonPath("$.error").value("Access denied: ADMIN role required"));

        mockMvc.perform(patch("/api/admin/applications/1/status")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // Preflight OPTIONS request allowed without token
        mockMvc.perform(options("/api/applications")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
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

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return loginJson.get("token").asText();
    }
}

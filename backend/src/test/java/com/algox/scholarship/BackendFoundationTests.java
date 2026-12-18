package com.algox.scholarship;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algox.scholarship.model.Scholarship;
import com.algox.scholarship.repository.ApplicationRepository;
import com.algox.scholarship.repository.ProfileRepository;
import com.algox.scholarship.repository.ScholarshipRepository;
import com.algox.scholarship.repository.UserRepository;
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

    private Scholarship seededScholarship;

    @BeforeEach
    void setUp() {
        applicationRepository.deleteAll();
        profileRepository.deleteAll();
        scholarshipRepository.deleteAll();
        userRepository.deleteAll();

        seededScholarship = scholarshipRepository.save(new Scholarship(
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
    }

    @Test
    void registerLoginProfileDocumentAndApplicationFlow() throws Exception {
        // 1. Protected endpoints reject missing tokens
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isUnauthorized());

        // 2. Register student
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Asha",
                                "email", "asha@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));

        // Duplicate registration returns 409
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Asha Duplicate",
                                "email", "ASHA@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isConflict());

        // 3. Login returns UUID token and user metadata
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "asha@example.com",
                                "password", "secret123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.name").value("Asha"))
                .andExpect(jsonPath("$.userId").isNumber())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("token").asText();

        // 4. Update and read student profile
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
                .andExpect(jsonPath("$.course").value("B.Tech"));

        mockMvc.perform(get("/api/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("Tamil Nadu"));

        // 5. Upload document (valid PDF uses generated filename, invalid extension rejected)
        MockMultipartFile badFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "bad".getBytes());
        mockMvc.perform(multipart("/api/documents")
                        .file(badFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        MockMultipartFile pdfFile = new MockMultipartFile(
                "file", "marksheet.pdf", "application/pdf", "%PDF-1.4 sample".getBytes());
        MvcResult uploadResult = mockMvc.perform(multipart("/api/documents")
                        .file(pdfFile)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentUrl").value(not("marksheet.pdf")))
                .andReturn();

        String documentUrl = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .get("documentUrl").asText();

        // 6. Submit application and list student's applications
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scholarshipId", seededScholarship.getId(),
                                "documentUrl", documentUrl
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.scholarshipName").value("Merit Excellence Award"));

        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].scholarshipName").value("Merit Excellence Award"))
                .andExpect(jsonPath("$[0].status").value("SUBMITTED"));
    }
}

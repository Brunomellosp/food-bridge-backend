package foodbridge.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import foodbridge.dto.ClaimDto;
import foodbridge.dto.DonationDto;
import foodbridge.dto.ErrorResponse;
import foodbridge.exception.GlobalExceptionHandler;
import foodbridge.model.User;
import foodbridge.repository.UserRepository;
import foodbridge.service.DonationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DonationControllerTest {

    private MockMvc mockMvc;
    private DonationService donationService;
    private UserRepository userRepository;
    private ObjectMapper objectMapper;

    private static final String DONOR_EMAIL = "donor@test.com";
    private static final UUID DONOR_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        donationService = mock(DonationService.class);
        userRepository = mock(UserRepository.class);

        DonationController controller = new DonationController(donationService, userRepository);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
        objectMapper = new ObjectMapper();

        // Simulate authenticated user in SecurityContext
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(DONOR_EMAIL, null, List.of())
        );

        // Mock repository lookup by email
        User mockUser = mock(User.class);
        when(mockUser.getId()).thenReturn(DONOR_ID);
        when(userRepository.findByEmail(DONOR_EMAIL)).thenReturn(Optional.of(mockUser));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // --- POST /api/v1/donations ---

    @Test
    void create_returnsOk_withValidPayload() throws Exception {
        DonationDto dto = buildDonationDto();
        when(donationService.create(any(), eq(DONOR_ID))).thenReturn(dto);

        mockMvc.perform(post("/api/v1/donations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(buildValidRequest())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("Pão careca"))
            .andExpect(jsonPath("$.quantity").value("12 unidades"))
            .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void create_returnsOk_withStringQuantity() throws Exception {
        // Reproduces the original 500: quantity sent as a string, not a number
        DonationDto dto = buildDonationDto();
        when(donationService.create(any(), eq(DONOR_ID))).thenReturn(dto);

        Map<String, Object> payload = Map.of(
            "title", "Pão careca",
            "description", "pão careta com leite",
            "category", "Padaria & Confeitaria",
            "weightKg", 12,
            "quantity", "12",           // String, as the form sends it
            "expiryDate", "2026-05-27T03:05:00.000Z",
            "urgencyLevel", "MEDIUM",
            "imageEmoji", "🍞",
            "donorId", DONOR_ID.toString(),   // Extra field — must be ignored
            "portionsEstimate", 24            // Extra field — must be ignored
        );

        mockMvc.perform(post("/api/v1/donations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isOk());
    }

    @Test
    void create_returns400_whenTitleIsMissing() throws Exception {
        Map<String, Object> payload = Map.of(
            "category", "Padaria & Confeitaria",
            "weightKg", 12.0,
            "quantity", "12",
            "expiryDate", "2026-06-01T10:00:00Z",
            "urgencyLevel", "MEDIUM",
            "imageEmoji", "🍞"
        );

        mockMvc.perform(post("/api/v1/donations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void create_returns400_whenWeightIsNull() throws Exception {
        Map<String, Object> payload = Map.of(
            "title", "Pão careca",
            "category", "Padaria & Confeitaria",
            "quantity", "12",
            "expiryDate", "2026-06-01T10:00:00Z",
            "urgencyLevel", "MEDIUM",
            "imageEmoji", "🍞"
        );

        mockMvc.perform(post("/api/v1/donations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void create_returns400_onBusinessError() throws Exception {
        when(donationService.create(any(), any()))
            .thenThrow(new IllegalArgumentException("Urgência inválida"));

        mockMvc.perform(post("/api/v1/donations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(buildValidRequest())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Urgência inválida"));
    }

    // --- POST /api/v1/donations/{id}/claim ---

    @Test
    void claim_returnsOk() throws Exception {
        UUID donationId = UUID.randomUUID();
        ClaimDto dto = buildClaimDto(donationId);
        when(donationService.claim(donationId, DONOR_ID)).thenReturn(dto);

        mockMvc.perform(post("/api/v1/donations/{id}/claim", donationId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CLAIMED"));
    }

    @Test
    void claim_returns400_whenNotAvailable() throws Exception {
        UUID donationId = UUID.randomUUID();
        when(donationService.claim(donationId, DONOR_ID))
            .thenThrow(new IllegalArgumentException("Doação não está mais disponível"));

        mockMvc.perform(post("/api/v1/donations/{id}/claim", donationId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Doação não está mais disponível"));
    }

    // --- PUT /api/v1/donations/{id}/in-transit ---

    @Test
    void markInTransit_returnsOk() throws Exception {
        UUID donationId = UUID.randomUUID();
        ClaimDto dto = buildClaimDto(donationId);
        when(donationService.markInTransit(donationId, DONOR_ID)).thenReturn(dto);

        mockMvc.perform(put("/api/v1/donations/{id}/in-transit", donationId))
            .andExpect(status().isOk());
    }

    @Test
    void markInTransit_returns400_whenNotPermitted() throws Exception {
        UUID donationId = UUID.randomUUID();
        when(donationService.markInTransit(donationId, DONOR_ID))
            .thenThrow(new IllegalArgumentException("Sem permissão para esta operação"));

        mockMvc.perform(put("/api/v1/donations/{id}/in-transit", donationId))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Sem permissão para esta operação"));
    }

    // --- PUT /api/v1/donations/{id}/delivered ---

    @Test
    void markDelivered_returnsOk() throws Exception {
        UUID donationId = UUID.randomUUID();
        ClaimDto dto = buildClaimDto(donationId);
        when(donationService.markDelivered(donationId, DONOR_ID)).thenReturn(dto);

        mockMvc.perform(put("/api/v1/donations/{id}/delivered", donationId))
            .andExpect(status().isOk());
    }

    // --- helpers ---

    private Map<String, Object> buildValidRequest() {
        return Map.of(
            "title", "Pão careca",
            "description", "pão careta com leite",
            "category", "Padaria & Confeitaria",
            "weightKg", 12.0,
            "quantity", "12 unidades",
            "expiryDate", "2026-06-01T10:00:00Z",
            "urgencyLevel", "MEDIUM",
            "imageEmoji", "🍞"
        );
    }

    private DonationDto buildDonationDto() {
        return new DonationDto(
            UUID.randomUUID().toString(),
            DONOR_ID.toString(),
            "Pão careca",
            "desc",
            "Padaria & Confeitaria",
            12.0,
            "12 unidades",
            Instant.now().plusSeconds(86400).toString(),
            "AVAILABLE",
            "MEDIUM",
            null, null, null,
            "🍞",
            24,
            Instant.now().toString()
        );
    }

    private ClaimDto buildClaimDto(UUID donationId) {
        return new ClaimDto(
            UUID.randomUUID().toString(),
            donationId.toString(),
            DONOR_ID.toString(),
            UUID.randomUUID().toString(),
            Instant.now().toString(),
            null, null,
            12.0,
            "CLAIMED"
        );
    }
}

package foodbridge.service;

import foodbridge.dto.ClaimDto;
import foodbridge.dto.DonationDto;
import foodbridge.dto.DonationRequest;
import foodbridge.model.Claim;
import foodbridge.model.Donation;
import foodbridge.model.enums.ClaimStatus;
import foodbridge.model.enums.DonationStatus;
import foodbridge.model.enums.UrgencyLevel;
import foodbridge.repository.ClaimRepository;
import foodbridge.repository.DonationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DonationServiceTest {

    private DonationRepository donationRepository;
    private ClaimRepository claimRepository;
    private DonationService donationService;

    @BeforeEach
    void setUp() {
        donationRepository = mock(DonationRepository.class);
        claimRepository = mock(ClaimRepository.class);
        donationService = new DonationService(donationRepository, claimRepository);
    }

    // --- toDto() null-safety ---

    @Test
    void toDto_throwsNPE_whenCreatedAtIsNull() {
        Donation d = buildDonation(UUID.randomUUID(), UUID.randomUUID());
        d.setCreatedAt(null); // simulates what save() returns before flush

        assertThrows(NullPointerException.class, () -> DonationService.toDto(d),
            "toDto must not be called on an entity whose @CreationTimestamp field is null");
    }

    @Test
    void toDto_succeeds_whenAllFieldsPopulated() {
        UUID id = UUID.randomUUID();
        UUID donorId = UUID.randomUUID();
        Donation d = buildDonation(id, donorId);

        DonationDto dto = DonationService.toDto(d);

        assertEquals(id.toString(), dto.id());
        assertEquals(donorId.toString(), dto.donorId());
        assertEquals("Pão careca", dto.title());
        assertEquals("12 unidades", dto.quantity());
        assertEquals("MEDIUM", dto.urgencyLevel());
        assertEquals("AVAILABLE", dto.status());
        assertNull(dto.claimedByNgoId());
        assertNotNull(dto.createdAt());
    }

    // --- create() ---

    @Test
    void create_succeedsWithStringQuantity() {
        UUID donorId = UUID.randomUUID();
        DonationRequest request = buildRequest("12 unidades");

        Donation saved = buildDonation(UUID.randomUUID(), donorId);
        when(donationRepository.saveAndFlush(any())).thenReturn(saved);

        DonationDto result = donationService.create(request, donorId);

        assertNotNull(result);
        assertEquals("Pão careca", result.title());
        assertEquals("12 unidades", result.quantity());
        verify(donationRepository).saveAndFlush(any());
    }

    @Test
    void create_setsPortionsEstimateFromWeightKg() {
        UUID donorId = UUID.randomUUID();
        DonationRequest request = buildRequest("5");

        Donation saved = buildDonation(UUID.randomUUID(), donorId);
        when(donationRepository.saveAndFlush(any())).thenReturn(saved);

        donationService.create(request, donorId);

        verify(donationRepository).saveAndFlush(argThat(d -> d.getPortionsEstimate() == 24)); // 12.0 * 2
    }

    @Test
    void create_parsesIsoInstantWithMilliseconds() {
        UUID donorId = UUID.randomUUID();
        DonationRequest request = buildRequest("10");
        request.setExpiryDate("2026-05-27T03:05:00.000Z"); // format sent by the browser

        Donation saved = buildDonation(UUID.randomUUID(), donorId);
        when(donationRepository.saveAndFlush(any())).thenReturn(saved);

        assertDoesNotThrow(() -> donationService.create(request, donorId));
    }

    @Test
    void create_throwsOnInvalidUrgencyLevel() {
        UUID donorId = UUID.randomUUID();
        DonationRequest request = buildRequest("5");
        request.setUrgencyLevel("INVALID");

        assertThrows(IllegalArgumentException.class, () -> donationService.create(request, donorId));
    }

    // --- claim() ---

    @Test
    void claim_succeeds_whenDonationIsAvailable() {
        UUID donationId = UUID.randomUUID();
        UUID ngoId = UUID.randomUUID();
        UUID donorId = UUID.randomUUID();

        Donation donation = buildDonation(donationId, donorId);
        when(donationRepository.findById(donationId)).thenReturn(Optional.of(donation));
        when(donationRepository.save(any())).thenReturn(donation);

        Claim savedClaim = buildClaim(UUID.randomUUID(), donationId, ngoId, donorId);
        when(claimRepository.saveAndFlush(any())).thenReturn(savedClaim);

        ClaimDto result = donationService.claim(donationId, ngoId);

        assertNotNull(result);
        assertEquals(ngoId.toString(), result.ngoId());
        assertEquals("CLAIMED", result.status());
    }

    @Test
    void claim_throwsWhenDonationNotFound() {
        when(donationRepository.findById(any())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
            () -> donationService.claim(UUID.randomUUID(), UUID.randomUUID()));
    }

    @Test
    void claim_throwsWhenDonationAlreadyClaimed() {
        UUID donationId = UUID.randomUUID();
        Donation donation = buildDonation(donationId, UUID.randomUUID());
        donation.setStatus(DonationStatus.CLAIMED);
        when(donationRepository.findById(donationId)).thenReturn(Optional.of(donation));

        assertThrows(IllegalArgumentException.class,
            () -> donationService.claim(donationId, UUID.randomUUID()));
    }

    // --- markInTransit() ---

    @Test
    void markInTransit_succeedsForClaimOwner() {
        UUID donationId = UUID.randomUUID();
        UUID ngoId = UUID.randomUUID();
        UUID donorId = UUID.randomUUID();

        Donation donation = buildDonation(donationId, donorId);
        donation.setStatus(DonationStatus.CLAIMED);
        when(donationRepository.findById(donationId)).thenReturn(Optional.of(donation));
        when(donationRepository.save(any())).thenReturn(donation);

        Claim claim = buildClaim(UUID.randomUUID(), donationId, ngoId, donorId);
        when(claimRepository.findByDonationId(donationId)).thenReturn(Optional.of(claim));
        when(claimRepository.save(any())).thenReturn(claim);

        ClaimDto result = donationService.markInTransit(donationId, ngoId);

        assertEquals("IN_TRANSIT", result.status());
    }

    @Test
    void markInTransit_throwsForWrongNgo() {
        UUID donationId = UUID.randomUUID();
        UUID realNgoId = UUID.randomUUID();
        UUID wrongNgoId = UUID.randomUUID();

        Donation donation = buildDonation(donationId, UUID.randomUUID());
        when(donationRepository.findById(donationId)).thenReturn(Optional.of(donation));

        Claim claim = buildClaim(UUID.randomUUID(), donationId, realNgoId, UUID.randomUUID());
        when(claimRepository.findByDonationId(donationId)).thenReturn(Optional.of(claim));

        assertThrows(IllegalArgumentException.class,
            () -> donationService.markInTransit(donationId, wrongNgoId));
    }

    // --- markDelivered() ---

    @Test
    void markDelivered_succeedsForClaimOwner() {
        UUID donationId = UUID.randomUUID();
        UUID ngoId = UUID.randomUUID();
        UUID donorId = UUID.randomUUID();

        Donation donation = buildDonation(donationId, donorId);
        donation.setStatus(DonationStatus.IN_TRANSIT);
        when(donationRepository.findById(donationId)).thenReturn(Optional.of(donation));
        when(donationRepository.save(any())).thenReturn(donation);

        Claim claim = buildClaim(UUID.randomUUID(), donationId, ngoId, donorId);
        claim.setStatus(ClaimStatus.IN_TRANSIT);
        when(claimRepository.findByDonationId(donationId)).thenReturn(Optional.of(claim));
        when(claimRepository.save(any())).thenReturn(claim);

        ClaimDto result = donationService.markDelivered(donationId, ngoId);

        assertEquals("DELIVERED", result.status());
    }

    // --- helpers ---

    private DonationRequest buildRequest(String quantity) {
        DonationRequest r = new DonationRequest();
        r.setTitle("Pão careca");
        r.setDescription("pão careta com leite");
        r.setCategory("Padaria & Confeitaria");
        r.setWeightKg(12.0);
        r.setQuantity(quantity);
        r.setExpiryDate("2026-06-01T10:00:00Z");
        r.setUrgencyLevel("MEDIUM");
        r.setImageEmoji("🍞");
        return r;
    }

    private Donation buildDonation(UUID id, UUID donorId) {
        Donation d = new Donation();
        d.setId(id);
        d.setDonorId(donorId);
        d.setTitle("Pão careca");
        d.setDescription("desc");
        d.setCategory("Padaria & Confeitaria");
        d.setWeightKg(12.0);
        d.setQuantity("12 unidades");
        d.setExpiryDate(Instant.parse("2026-06-01T10:00:00Z"));
        d.setStatus(DonationStatus.AVAILABLE);
        d.setUrgencyLevel(UrgencyLevel.MEDIUM);
        d.setImageEmoji("🍞");
        d.setPortionsEstimate(24);
        d.setCreatedAt(Instant.now()); // Simulates what saveAndFlush() returns after Hibernate flush
        return d;
    }

    private Claim buildClaim(UUID id, UUID donationId, UUID ngoId, UUID donorId) {
        Claim c = new Claim();
        c.setId(id);
        c.setDonationId(donationId);
        c.setNgoId(ngoId);
        c.setDonorId(donorId);
        c.setWeightKg(12.0);
        c.setStatus(ClaimStatus.CLAIMED);
        c.setClaimedAt(Instant.now()); // Simulates what saveAndFlush() returns after Hibernate flush
        return c;
    }
}

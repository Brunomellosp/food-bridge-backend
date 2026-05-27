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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DonationService {

    private final DonationRepository donationRepository;
    private final ClaimRepository claimRepository;

    @Transactional
    public DonationDto create(DonationRequest request, UUID donorId) {
        Donation donation = new Donation();
        donation.setDonorId(donorId);
        donation.setTitle(request.getTitle());
        donation.setDescription(request.getDescription());
        donation.setCategory(request.getCategory());
        donation.setWeightKg(request.getWeightKg());
        donation.setQuantity(request.getQuantity());
        donation.setExpiryDate(Instant.parse(request.getExpiryDate()));
        donation.setUrgencyLevel(UrgencyLevel.valueOf(request.getUrgencyLevel()));
        donation.setImageEmoji(request.getImageEmoji());
        donation.setPortionsEstimate((int) (request.getWeightKg() * 2));
        return toDto(donationRepository.saveAndFlush(donation));
    }

    @Transactional
    public ClaimDto claim(UUID donationId, UUID ngoId) {
        Donation donation = donationRepository.findById(donationId)
            .orElseThrow(() -> new IllegalArgumentException("Doação não encontrada"));
        if (donation.getStatus() != DonationStatus.AVAILABLE) {
            throw new IllegalArgumentException("Doação não está mais disponível");
        }

        Instant now = Instant.now();
        donation.setStatus(DonationStatus.CLAIMED);
        donation.setClaimedByNgoId(ngoId);
        donation.setClaimedAt(now);
        donationRepository.save(donation);

        Claim claim = new Claim();
        claim.setDonationId(donationId);
        claim.setNgoId(ngoId);
        claim.setDonorId(donation.getDonorId());
        claim.setWeightKg(donation.getWeightKg());
        return toDto(claimRepository.saveAndFlush(claim));
    }

    @Transactional
    public ClaimDto markInTransit(UUID donationId, UUID ngoId) {
        Donation donation = donationRepository.findById(donationId)
            .orElseThrow(() -> new IllegalArgumentException("Doação não encontrada"));
        Claim claim = claimRepository.findByDonationId(donationId)
            .orElseThrow(() -> new IllegalArgumentException("Claim não encontrado"));
        if (!claim.getNgoId().equals(ngoId)) {
            throw new IllegalArgumentException("Sem permissão para esta operação");
        }

        donation.setStatus(DonationStatus.IN_TRANSIT);
        donationRepository.save(donation);
        claim.setStatus(ClaimStatus.IN_TRANSIT);
        claim.setConfirmedAt(Instant.now());
        return toDto(claimRepository.save(claim));
    }

    @Transactional
    public ClaimDto markDelivered(UUID donationId, UUID ngoId) {
        Donation donation = donationRepository.findById(donationId)
            .orElseThrow(() -> new IllegalArgumentException("Doação não encontrada"));
        Claim claim = claimRepository.findByDonationId(donationId)
            .orElseThrow(() -> new IllegalArgumentException("Claim não encontrado"));
        if (!claim.getNgoId().equals(ngoId)) {
            throw new IllegalArgumentException("Sem permissão para esta operação");
        }

        Instant now = Instant.now();
        donation.setStatus(DonationStatus.DELIVERED);
        donation.setDeliveredAt(now);
        donationRepository.save(donation);
        claim.setStatus(ClaimStatus.DELIVERED);
        claim.setDeliveredAt(now);
        return toDto(claimRepository.save(claim));
    }

    public static DonationDto toDto(Donation d) {
        return new DonationDto(
            d.getId().toString(),
            d.getDonorId().toString(),
            d.getTitle(),
            d.getDescription(),
            d.getCategory(),
            d.getWeightKg(),
            d.getQuantity(),
            d.getExpiryDate().toString(),
            d.getStatus().name(),
            d.getUrgencyLevel().name(),
            d.getClaimedByNgoId() != null ? d.getClaimedByNgoId().toString() : null,
            d.getClaimedAt() != null ? d.getClaimedAt().toString() : null,
            d.getDeliveredAt() != null ? d.getDeliveredAt().toString() : null,
            d.getImageEmoji(),
            d.getPortionsEstimate(),
            d.getCreatedAt().toString()
        );
    }

    public static ClaimDto toDto(Claim c) {
        return new ClaimDto(
            c.getId().toString(),
            c.getDonationId().toString(),
            c.getNgoId().toString(),
            c.getDonorId().toString(),
            c.getClaimedAt().toString(),
            c.getConfirmedAt() != null ? c.getConfirmedAt().toString() : null,
            c.getDeliveredAt() != null ? c.getDeliveredAt().toString() : null,
            c.getWeightKg(),
            c.getStatus().name()
        );
    }
}

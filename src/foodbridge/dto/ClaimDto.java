package foodbridge.dto;

public record ClaimDto(
    String id,
    String donationId,
    String ngoId,
    String donorId,
    String claimedAt,
    String confirmedAt,
    String deliveredAt,
    double weightKg,
    String status
) {}

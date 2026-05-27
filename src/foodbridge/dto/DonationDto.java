package foodbridge.dto;

public record DonationDto(
    String id,
    String donorId,
    String title,
    String description,
    String category,
    double weightKg,
    String quantity,
    String expiryDate,
    String status,
    String urgencyLevel,
    String claimedByNgoId,
    String claimedAt,
    String deliveredAt,
    String imageEmoji,
    int portionsEstimate,
    String createdAt
) {}

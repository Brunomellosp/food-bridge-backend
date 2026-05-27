package foodbridge.dto;

public record UserProfileDto(
    String id,
    String name,
    String email,
    String role,
    String address,
    Double lat,
    Double lng,
    String phone,
    String cnpj,
    String category,
    boolean verified,
    String joinedAt
) {}

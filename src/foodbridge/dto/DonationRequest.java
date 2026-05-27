package foodbridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class DonationRequest {

    @NotBlank(message = "Título é obrigatório")
    private String title;

    private String description;

    @NotBlank(message = "Categoria é obrigatória")
    private String category;

    @NotNull(message = "Peso é obrigatório")
    @Positive(message = "Peso deve ser positivo")
    private Double weightKg;

    @NotBlank(message = "Quantidade é obrigatória")
    private String quantity;

    @NotBlank(message = "Data de validade é obrigatória")
    private String expiryDate;

    @NotBlank(message = "Urgência é obrigatória")
    private String urgencyLevel;

    @NotBlank(message = "Emoji é obrigatório")
    private String imageEmoji;
}

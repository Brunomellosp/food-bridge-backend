package foodbridge.dto;

import foodbridge.model.enums.Category;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NgoRegisterRequest extends RegisterRequest {

    @NotNull(message = "A categoria da ONG é obrigatória")
    private Category category;
}

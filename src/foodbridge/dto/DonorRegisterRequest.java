package foodbridge.dto;

import foodbridge.model.enums.DonorCategory;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DonorRegisterRequest extends RegisterRequest {

    @NotNull(message = "É obrigatório indicar a categoria do doador")
    private DonorCategory category;
}

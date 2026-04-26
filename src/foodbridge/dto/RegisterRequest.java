package foodbridge.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import foodbridge.model.enums.UserType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "userType",
    visible = true
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = DonorRegisterRequest.class, name = "DONOR"),
    @JsonSubTypes.Type(value = NgoRegisterRequest.class, name = "NGO")
})
public abstract class RegisterRequest {

    @NotBlank(message = "Nome é obrigatório")
    private String name;

    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Senha é obrigatório")
    @Size(min = 6, message = "Senha deve ter pelo menos 6 caracteres")
    private String password;

    @NotBlank(message = "Endereço é obrigatório")
    private String address;

    private Double lat;

    private Double lng;

    @NotBlank(message = "Telefone é obrigatório")
    private String phone;

    @NotBlank(message = "CNPJ é obrigatório")
    @Size(min = 14, max = 14, message = "CNPJ deve ter exatamente 14 caracteres")
    private String cnpj;

    @NotNull(message = "É obrigatório indicar a categoria da organização")
    private UserType userType;
}

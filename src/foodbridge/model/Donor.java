package foodbridge.model;

import foodbridge.model.enums.DonorCategory;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true, onlyExplicitlyIncluded = true)
@DiscriminatorValue("DONOR")
public class Donor extends User {

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private DonorCategory category;
}

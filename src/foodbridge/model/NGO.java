package foodbridge.model;

import foodbridge.model.enums.NgoCategory;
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
@DiscriminatorValue("NGO")
public class NGO extends User {

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false)
    private NgoCategory category;
}

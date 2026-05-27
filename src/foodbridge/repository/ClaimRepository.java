package foodbridge.repository;

import foodbridge.model.Claim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ClaimRepository extends JpaRepository<Claim, UUID> {
    List<Claim> findByNgoId(UUID ngoId);
    Optional<Claim> findByDonationId(UUID donationId);
}

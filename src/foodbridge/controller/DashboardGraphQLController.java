package foodbridge.controller;

import foodbridge.dto.ClaimDto;
import foodbridge.dto.DonationDto;
import foodbridge.dto.UserProfileDto;
import foodbridge.model.Donation;
import foodbridge.model.Donor;
import foodbridge.model.NGO;
import foodbridge.model.User;
import foodbridge.repository.ClaimRepository;
import foodbridge.repository.DonationRepository;
import foodbridge.repository.UserRepository;
import foodbridge.service.DonationService;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequiredArgsConstructor
public class DashboardGraphQLController {

    private final UserRepository userRepository;
    private final DonationRepository donationRepository;
    private final ClaimRepository claimRepository;

    @QueryMapping
    public UserProfileDto me() {
        return toProfileDto(currentUser());
    }

    @QueryMapping
    public List<DonationDto> donations(
        @Argument String status,
        @Argument String urgencyLevel,
        @Argument String category
    ) {
        return donationRepository.findAll().stream()
            .filter(d -> status == null || d.getStatus().name().equals(status))
            .filter(d -> urgencyLevel == null || d.getUrgencyLevel().name().equals(urgencyLevel))
            .filter(d -> category == null || d.getCategory().equals(category))
            .map(DonationService::toDto)
            .collect(Collectors.toList());
    }

    @QueryMapping
    public List<DonationDto> myDonations(@Argument String status) {
        return donationRepository.findByDonorId(currentUser().getId()).stream()
            .filter(d -> status == null || d.getStatus().name().equals(status))
            .map(DonationService::toDto)
            .collect(Collectors.toList());
    }

    @QueryMapping
    public List<ClaimDto> myClaims() {
        return claimRepository.findByNgoId(currentUser().getId()).stream()
            .map(DonationService::toDto)
            .collect(Collectors.toList());
    }

    @QueryMapping
    public List<UserProfileDto> users() {
        return userRepository.findAll().stream()
            .map(this::toProfileDto)
            .collect(Collectors.toList());
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
    }

    private UserProfileDto toProfileDto(User user) {
        String role;
        String category;
        if (user instanceof Donor donor) {
            role = "DONOR";
            category = donor.getCategory().name();
        } else {
            role = "NGO";
            category = ((NGO) user).getCategory().name();
        }
        String avatar = Arrays.stream(user.getName().split(" "))
            .filter(s -> !s.isEmpty())
            .limit(2)
            .map(s -> String.valueOf(s.charAt(0)).toUpperCase())
            .collect(Collectors.joining());
        return new UserProfileDto(
            user.getId().toString(),
            user.getName(),
            user.getEmail(),
            role,
            user.getAddress(),
            user.getLat(),
            user.getLng(),
            user.getPhone(),
            user.getCnpj(),
            category,
            user.getIsVerified(),
            user.getCreatedAt().toString()
        );
    }
}

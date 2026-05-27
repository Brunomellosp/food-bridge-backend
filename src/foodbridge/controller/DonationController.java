package foodbridge.controller;

import foodbridge.dto.ClaimDto;
import foodbridge.dto.DonationDto;
import foodbridge.dto.DonationRequest;
import foodbridge.dto.ErrorResponse;
import foodbridge.model.User;
import foodbridge.repository.UserRepository;
import foodbridge.service.DonationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/donations")
@RequiredArgsConstructor
public class DonationController {

    private final DonationService donationService;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody DonationRequest request) {
        try {
            DonationDto dto = donationService.create(request, currentUserId());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    @PostMapping("/{id}/claim")
    public ResponseEntity<?> claim(@PathVariable UUID id) {
        try {
            ClaimDto dto = donationService.claim(id, currentUserId());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    @PutMapping("/{id}/in-transit")
    public ResponseEntity<?> markInTransit(@PathVariable UUID id) {
        try {
            ClaimDto dto = donationService.markInTransit(id, currentUserId());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    @PutMapping("/{id}/delivered")
    public ResponseEntity<?> markDelivered(@PathVariable UUID id) {
        try {
            ClaimDto dto = donationService.markDelivered(id, currentUserId());
            return ResponseEntity.ok(dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
    }

    private UUID currentUserId() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));
        return user.getId();
    }
}

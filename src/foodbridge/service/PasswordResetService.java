package foodbridge.service;

import foodbridge.dto.ForgotPasswordRequest;
import foodbridge.dto.ResetPasswordRequest;
import foodbridge.model.PasswordResetCode;
import foodbridge.model.User;
import foodbridge.repository.PasswordResetCodeRepository;
import foodbridge.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetCodeRepository passwordResetCodeRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void sendResetCode(ForgotPasswordRequest request) {
        // Don't reveal whether the email exists — send silently if found
        userRepository.findByEmail(request.getEmail()).ifPresent(user -> {
            passwordResetCodeRepository.deleteByEmail(request.getEmail());

            String code = generateCode();
            Instant expiresAt = Instant.now().plusSeconds(15 * 60);

            passwordResetCodeRepository.save(new PasswordResetCode(request.getEmail(), code, expiresAt));
            emailService.sendPasswordResetCode(request.getEmail(), code);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetCode resetCode = passwordResetCodeRepository
            .findByEmailAndCode(request.getEmail(), request.getCode())
            .orElseThrow(() -> new IllegalArgumentException("Código inválido ou expirado"));

        if (resetCode.getExpiresAt().isBefore(Instant.now())) {
            passwordResetCodeRepository.delete(resetCode);
            throw new IllegalArgumentException("Código inválido ou expirado");
        }

        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        passwordResetCodeRepository.delete(resetCode);
    }

    private String generateCode() {
        return String.format("%06d", new SecureRandom().nextInt(1_000_000));
    }
}

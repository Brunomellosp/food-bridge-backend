package foodbridge.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void sendPasswordResetCode(String toEmail, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("FoodBridge — Redefinição de senha");
        message.setText(
            "Você solicitou a redefinição de senha no FoodBridge.\n\n" +
            "Seu código de verificação é: " + code + "\n\n" +
            "Este código expira em 15 minutos.\n\n" +
            "Se você não solicitou isso, ignore este e-mail."
        );
        mailSender.send(message);
    }
}

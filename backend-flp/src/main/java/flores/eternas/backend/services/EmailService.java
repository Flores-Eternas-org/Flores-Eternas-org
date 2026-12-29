package flores.eternas.backend.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    private final String from;

    public EmailService(@Value("${MAIL_FROM:}") String from) {
        this.from = from;
    }

    public void enviarEmail(String destino, String asunto, String cuerpoHtml) {
        if (from == null || from.isBlank() || mailSender == null) {
            log.info("Correo no enviado (SMTP no configurado). Modo consola:\nPara: {}\nAsunto: {}\nCuerpo:\n{}",
                    destino, asunto, cuerpoHtml);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(destino);
            helper.setSubject(asunto);
            helper.setText(cuerpoHtml, true);
            mailSender.send(message);
            log.info("Email enviado a {}", destino);
        } catch (Exception e) {
            log.error("Error al enviar email a {}: {}", destino, e.getMessage());
        }
    }
}

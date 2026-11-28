package com.dakart.ecommerce.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSender = mailSenderProvider.getIfAvailable();
    }

    public boolean isSmtpConfigured() {
        return mailSender != null
                && mailHost != null && !mailHost.isBlank()
                && mailUsername != null && !mailUsername.isBlank()
                && !mailUsername.contains("yourmail");
    }

    public void sendEmail(String to, String subject, String body) {
        if (isSmtpConfigured()) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(mailUsername);
                message.setTo(to);
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
                log.info("Email sent to {} | Subject: {}", to, subject);
                return;
            } catch (Exception ex) {
                log.warn("Failed to send SMTP email to {}: {}. Falling back to log output.", to, ex.getMessage());
            }
        }
        log.info("=== DEMO EMAIL DISPATCH ===\nTo: {}\nSubject: {}\n{}\n===========================", to, subject, body);
    }
}

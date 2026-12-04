package com.afb.pos_backend.common.email.service.factory;

import com.afb.pos_backend.common.email.branding.EmailLogoProvider;
import com.afb.pos_backend.common.dto.EmailSenderProvider;
import com.afb.pos_backend.common.email.service.EmailSender;
import com.afb.pos_backend.common.email.service.implementation.EmailSenderAWS;
import com.afb.pos_backend.common.email.service.implementation.EmailSenderSMTP;
import com.afb.pos_backend.common.email.service.implementation.EmailSenderSendGrid;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;

@Service
@Log4j2
public class EmailSenderFactory {

    private final String awsRegion;
    private final String awsFromEmail;

    private final String sendGridApiKey;
    private final String sendGridFromEmail;

    private final String smtpHost;
    private final String smtpPort;
    private final String smtpUsername;
    private final String smtpPassword;
    private final String smtpFromEmail;
    private final boolean smtpSecure;

    private final TemplateEngine templateEngine;
    private final EmailLogoProvider logoProvider;

    @Autowired
    public EmailSenderFactory(@Value("${app.aws.region}") String awsRegion,
                              @Value("${app.aws.ses.from}") String awsFromEmail,
                              @Value("${app.send-grid-key}") String sendGridApiKey,
                              @Value("${app.send-grid-from}") String sendGridFromEmail,
                              @Value("${app.smtp.host}") String smtpHost,
                              @Value("${app.smtp.port}") String smtpPort,
                              @Value("${app.smtp.username}") String smtpUsername,
                              @Value("${app.smtp.password}") String smtpPassword,
                              @Value("${app.smtp.from}") String smtpFromEmail,
                              @Value("${app.smtp.secure:false}") boolean smtpSecure,
                              TemplateEngine templateEngine,
                              EmailLogoProvider logoProvider) {
        this.awsRegion = awsRegion;
        this.awsFromEmail = awsFromEmail;
        this.sendGridApiKey = sendGridApiKey;
        this.sendGridFromEmail = sendGridFromEmail;
        this.smtpHost = smtpHost;
        this.smtpPort = smtpPort;
        this.smtpUsername = smtpUsername;
        this.smtpPassword = smtpPassword;
        this.smtpFromEmail = smtpFromEmail;
        this.smtpSecure = smtpSecure;
        this.templateEngine = templateEngine;
        this.logoProvider = logoProvider;
    }

    public EmailSender getEmailSender(EmailSenderProvider provider) {
        return switch (provider) {
            case SENDGRID -> new EmailSenderSendGrid(sendGridApiKey, sendGridFromEmail, templateEngine, logoProvider);
            case AWS_SES -> new EmailSenderAWS(awsRegion, awsFromEmail, templateEngine, logoProvider);
            case SMTP -> new EmailSenderSMTP(smtpHost, smtpPort, smtpUsername, smtpPassword, smtpFromEmail, smtpSecure, templateEngine, logoProvider);
            default -> {
                log.error("Proveedor de correo no soportado: {}", provider.name());
                throw new IllegalArgumentException("Proveedor de correo no soportado: " + provider.name());
            }
        };
    }

}

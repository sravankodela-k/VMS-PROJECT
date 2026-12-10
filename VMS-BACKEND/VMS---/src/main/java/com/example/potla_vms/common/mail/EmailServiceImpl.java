package com.example.potla_vms.common.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.example.potla_vms.common.config.AppProperties;
import com.example.potla_vms.common.exception.BusinessRuleException;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AppProperties props;

    public EmailServiceImpl(ObjectProvider<JavaMailSender> mailSenderProvider, AppProperties props) {
        this.mailSenderProvider = mailSenderProvider;
        this.props = props;
    }

    @Override
    public void sendPasswordReset(String to, String fullName, String resetLink, int expiryMinutes) {
        String body = "Hello " + fullName + ",\n\n"
                + "We received a request to reset your VMS password. Use the link below to choose a new one:\n\n"
                + resetLink + "\n\n"
                + "The link is valid for " + expiryMinutes + " minutes and can be used once.\n"
                + "If you did not request this, you can ignore this email.\n";
        send(to, "VMS - Reset your password", body);
    }

    @Override
    public void sendLoginOtp(String to, String fullName, String otp, int expiryMinutes) {
        String body = "Hello " + fullName + ",\n\n"
                + "Your VMS verification code is: " + otp + "\n\n"
                + "It is valid for " + expiryMinutes + " minutes. Never share this code with anyone.\n";
        send(to, "VMS - Your verification code", body);
    }

    @Override
    public void sendMessage(String to, String subject, String body) {
        send(to, subject, body);
    }

    private void send(String to, String subject, String body) {
        if (!props.mail().enabled()) {
            // LOCAL DEVELOPMENT ONLY (app.mail.enabled=false): the message is printed instead of being sent.
            log.info("[DEV MAIL - nothing was sent] To: {} | Subject: {}\n{}", to, subject, body);
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            throw new BusinessRuleException("EMAIL_NOT_CONFIGURED", "Email delivery is not configured on the server.");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(props.mail().from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        try {
            sender.send(message);
        } catch (MailException e) {
            log.warn("Email delivery failed ({})", e.getClass().getSimpleName());
            throw new BusinessRuleException("EMAIL_DELIVERY_FAILED",
                    "We could not send the email right now. Please try again later.");
        }
    }
}

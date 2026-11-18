package com.jmit.preplacement.config;

import com.jmit.preplacement.service.Mailer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

/**
 * Chooses how email is sent. With MAIL_HOST, MAIL_USER, MAIL_PASSWORD and MAIL_FROM set, mail goes out over SMTP.
 * Without them the app still works: it logs that an email was not sent, and staff reset passwords by hand.
 */
@Configuration
public class MailConfig {

    private static final Logger log = LoggerFactory.getLogger(MailConfig.class);

    @Bean
    public Mailer mailer(ObjectProvider<JavaMailSender> sender, AppProperties props,
                         @Value("${spring.mail.host:}") String host) {
        JavaMailSender s = sender.getIfAvailable();
        String from = props.mail().from();
        if (s == null || host == null || host.isBlank() || from == null || from.isBlank()) {
            return (to, subject, body) ->
                    log.info("Email to {} was NOT sent (mail is not configured): {}", to, subject);
        }
        return (to, subject, body) -> {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(to);
            m.setSubject(subject);
            m.setText(body);
            try {
                s.send(m);
            } catch (RuntimeException e) {
                log.warn("Could not send email to {}: {}", to, e.getMessage());
            }
        };
    }
}

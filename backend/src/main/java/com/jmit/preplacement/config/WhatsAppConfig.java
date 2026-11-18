package com.jmit.preplacement.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.service.CloudApiWhatsAppSender;
import com.jmit.preplacement.service.WhatsAppSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Real WhatsApp sending only when the Meta settings are present; otherwise a stand-in that reports NOT_CONFIGURED. */
@Configuration
public class WhatsAppConfig {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppConfig.class);

    @Bean
    public WhatsAppSender whatsAppSender(AppProperties props, ObjectMapper json) {
        if (props.whatsapp().configured()) {
            log.info("WhatsApp reminders are enabled");
            return new CloudApiWhatsAppSender(props.whatsapp(), json);
        }
        return (phone, name) -> WhatsAppSender.Status.NOT_CONFIGURED;
    }
}

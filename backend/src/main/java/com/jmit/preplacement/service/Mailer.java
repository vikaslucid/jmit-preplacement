package com.jmit.preplacement.service;

/** Sends one plain-text email. Implemented by SMTP when mail is configured, otherwise it only logs. */
public interface Mailer {
    void send(String to, String subject, String body);
}

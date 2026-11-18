package com.jmit.preplacement.service;

/** Sends one WhatsApp template message. The real one talks to Meta; tests and unconfigured installs use a stand-in. */
public interface WhatsAppSender {

    enum Status { SENT, FAILED, NOT_CONFIGURED }

    /** @param phone digits with country code; @param studentName fills the template's single variable */
    Status send(String phone, String studentName);
}

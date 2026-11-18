package com.jmit.preplacement.dto;

import jakarta.validation.constraints.Size;

public final class ContactDtos {
    private ContactDtos() { }

    /** phone may be blank (to remove the number). A 10-digit Indian number gets 91 in front. */
    public record ContactRequest(@Size(max = 20) String phone, boolean whatsappOptIn) { }

    public record ContactView(String phone, boolean whatsappOptIn) { }
}

package com.jmit.preplacement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Remembers that a content pack (for example "coding-btech") was already loaded, so deleted items never come back. */
@Entity
@Table(name = "seed_markers")
public class SeedMarker {

    @Id
    @Column(length = 60)
    private String name;

    protected SeedMarker() { }

    public SeedMarker(String name) {
        this.name = name;
    }

    public String getName() { return name; }
}

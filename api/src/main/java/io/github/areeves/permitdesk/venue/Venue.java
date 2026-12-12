package io.github.areeves.permitdesk.venue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Venue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Column(name = "is_park")
    private boolean park;

    protected Venue() {}

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isPark() {
        return park;
    }
}

package dev.supporthub.mcp.customer;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Enumerated(EnumType.STRING)
    private Plan plan;

    private Instant createdAt;

    protected Customer() { }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Plan getPlan() { return plan; }
    public Instant getCreatedAt() { return createdAt; }
}

package dev.supporthub.mcp.customer;

public record CustomerView(long id, String name, Plan plan) {

    public static CustomerView of(Customer c) {
        return new CustomerView(c.getId(), c.getName(), c.getPlan());
    }
}

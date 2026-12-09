package dev.supporthub.mcp.customer;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    public List<CustomerView> listCustomers() {
        return customers.findAllByOrderByNameAsc().stream()
                .map(CustomerView::of)
                .toList();
    }
}

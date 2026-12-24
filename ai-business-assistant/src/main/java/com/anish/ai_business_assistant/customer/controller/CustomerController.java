package com.anish.ai_business_assistant.customer.controller;

import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import com.anish.ai_business_assistant.customer.dto.CustomerResponse;
import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.service.CustomerService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // Create customer
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse createCustomer(
            @Valid @RequestBody CustomerRequest request) {

        Customer savedCustomer = customerService.createCustomer(request);

        return mapToResponse(savedCustomer);
    }

    // Get all customers
    @GetMapping
    public List<CustomerResponse> getAllCustomers() {
        return customerService.getAllCustomers()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get customer by ID
    @GetMapping("/{id}")
    public CustomerResponse getCustomerById(@PathVariable Long id) {
        return mapToResponse(customerService.getCustomerById(id));
    }

    // Get customer by email
    @GetMapping("/email/{email}")
    public CustomerResponse getCustomerByEmail(@PathVariable String email) {
        return mapToResponse(customerService.getCustomerByEmail(email));
    }

    // Search customers by name
    @GetMapping("/search")
    public List<CustomerResponse> searchCustomersByName(
            @RequestParam String name) {

        return customerService.searchCustomersByName(name)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Entity to Response DTO mapping
    private CustomerResponse mapToResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getCompany(),
                customer.getPhone(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }

}
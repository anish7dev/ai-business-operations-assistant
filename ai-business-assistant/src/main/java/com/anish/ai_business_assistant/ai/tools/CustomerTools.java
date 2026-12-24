package com.anish.ai_business_assistant.ai.tools;

import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.service.CustomerService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CustomerTools {

    private final CustomerService customerService;

    public CustomerTools(CustomerService customerService) {
        this.customerService = customerService;
    }

    @Tool(description = "Search for customers using their name. " +
            "Use this tool whenever the user asks for information about a customer.")
    public String searchCustomers(
            @ToolParam(description = "Full or partial name of the customer")
            String name) {

        List<Customer> customers =
                customerService.searchCustomersByName(name);

        if (customers.isEmpty()) {
            return "No customers found with name: " + name;
        }

        return customers.stream()
                .map(customer ->
                        "Customer ID: " + customer.getId() +
                                ", Name: " + customer.getName() +
                                ", Email: " + customer.getEmail() +
                                ", Company: " + customer.getCompany())
                .toList()
                .toString();
    }
}

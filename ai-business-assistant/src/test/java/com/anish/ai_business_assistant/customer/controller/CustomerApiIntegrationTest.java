package com.anish.ai_business_assistant.customer.controller;

import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.repository.CustomerRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/*
What are we testing?
Create customer  ------> HTTP POST → Controller → Service → Repository → PostgreSQL
Duplicate customer ------> Duplicate-email validation and HTTP 409 response
Fetch customer  ------> HTTP GET → Controller → Service → Repository → JSON response

*/

@SpringBootTest
@AutoConfigureMockMvc
class CustomerApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void cleanDatabase() {
        customerRepository.deleteAll();
    }

    @AfterEach
    void cleanDatabaseAfterTest() {
        customerRepository.deleteAll();
    }

    @Test
    void shouldCreateCustomerThroughHttpRequest() throws Exception {

        String requestBody = """
                {
                    "name": "Rahul Sharma",
                    "email": "rahul@example.com",
                    "company": "ABC Technologies",
                    "phone": "9999999999"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType("application/json")
                        .content(requestBody))
                .andExpect(status().isCreated());

        Customer savedCustomer = customerRepository.findByEmail(
                "rahul@example.com"
        ).orElseThrow();

        assertEquals("Rahul Sharma", savedCustomer.getName());
        assertEquals("ABC Technologies", savedCustomer.getCompany());
    }

    @Test
    void shouldReturnConflictWhenDuplicateCustomerIsCreated() throws Exception {

        customerRepository.save(
                Customer.create(
                        "Rahul Sharma",
                        "rahul@example.com",
                        "ABC Technologies",
                        "9999999999"
                )
        );

        String requestBody = """
                {
                    "name": "Another Rahul",
                    "email": "rahul@example.com",
                    "company": "XYZ Technologies",
                    "phone": "8888888888"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType("application/json")
                        .content(requestBody))
                .andExpect(status().isConflict());

        assertEquals(1, customerRepository.count());
    }

    @Test
    void shouldFetchCustomerThroughHttpRequest() throws Exception {

        Customer customer = customerRepository.save(
                Customer.create(
                        "Amit Verma",
                        "amit@example.com",
                        "Tech Solutions",
                        "9876543210"
                )
        );

        mockMvc.perform(get("/api/customers/" + customer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Amit Verma"))
                .andExpect(jsonPath("$.email").value("amit@example.com"));
    }
}
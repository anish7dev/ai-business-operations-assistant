package com.anish.ai_business_assistant.customer.controller;

import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.NoSuchElementException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    private Customer createCustomer() {

        Customer customer = Customer.create(
                "Rahul",
                "rahul@example.com",
                "ABC",
                "9999999999"
        );

        return customer;
    }

    @Test
    void shouldCreateCustomerSuccessfully() throws Exception {

        // Arrange
        Customer customer = createCustomer();

        when(customerService.createCustomer(any(CustomerRequest.class)))
                .thenReturn(customer);

        String requestJson = """
                {
                    "name": "Rahul",
                    "email": "rahul@example.com",
                    "company": "ABC",
                    "phone": "9999999999"
                }
                """;

        // Act & Assert
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Rahul"))
                .andExpect(jsonPath("$.email").value("rahul@example.com"))
                .andExpect(jsonPath("$.company").value("ABC"));

        // Verify
        verify(customerService, times(1))
                .createCustomer(any(CustomerRequest.class));
    }

    @Test
    void shouldGetAllCustomersSuccessfully() throws Exception {

        // Arrange
        Customer customer = createCustomer();

        when(customerService.getAllCustomers())
                .thenReturn(List.of(customer));

        // Act & Assert
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Rahul"))
                .andExpect(jsonPath("$[0].email").value("rahul@example.com"));

        // Verify
        verify(customerService).getAllCustomers();
    }

    @Test
    void shouldGetCustomerByIdSuccessfully() throws Exception {

        // Arrange
        Customer customer = createCustomer();

        // stubbing
        when(customerService.getCustomerById(1L))
                .thenReturn(customer);

        // Act & Assert
        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rahul"))
                .andExpect(jsonPath("$.email").value("rahul@example.com"));

        // Verify
        verify(customerService).getCustomerById(1L);
    }

    @Test
    void shouldGetCustomerByEmailSuccessfully() throws Exception {

        // Arrange
        Customer customer = createCustomer();

        when(customerService.getCustomerByEmail("rahul@example.com"))
                .thenReturn(customer);

        // Act & Assert
        mockMvc.perform(get("/api/customers/email/rahul@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rahul"))
                .andExpect(jsonPath("$.email").value("rahul@example.com"));

        // Verify
        verify(customerService).getCustomerByEmail("rahul@example.com");
    }

    @Test
    void shouldSearchCustomersByNameSuccessfully() throws Exception {

        // Arrange
        Customer customer = createCustomer();

        when(customerService.searchCustomersByName("Rahul"))
                .thenReturn(List.of(customer));

        // Act & Assert
        mockMvc.perform(get("/api/customers/search")
                        .param("name", "Rahul"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Rahul"));

        // Verify
        verify(customerService).searchCustomersByName("Rahul");
    }


    /*Test 1: Invalid request → HTTP 400
    Scenario: A client sends an invalid customer request, such as a blank name and invalid email.

    Expected behaviour:
            - Spring's validation should reject the request.
            - CustomerController should not proceed with customer creation.
            - API should return 400 Bad Request.*/

    @Test
    void shouldReturn400WhenRequestIsInvalid() throws Exception {

        String requestJson = """
            {
                "name": "",
                "email": "invalid-email",
                "company": "ABC",
                "phone": "9999999999"
            }
            """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).createCustomer(any(CustomerRequest.class));
    }

    /*Test 2: Duplicate email → HTTP 409
    Scenario: A customer already exists with the submitted email.

    Our service throws IllegalArgumentException, and the global exception handler maps it to HTTP 409.*/

    /*What are we testing here?

    We are simulating a service failure using Mockito.
    The actual service isn't checking PostgreSQL for duplicate emails. Instead,
    we're telling the mocked service to throw an exception and checking whether the controller's exception-handling layer converts it into HTTP 409.*/

    @Test
    void shouldReturn409WhenEmailAlreadyExists() throws Exception {

        String requestJson = """
            {
                "name": "Rahul",
                "email": "rahul@example.com",
                "company": "ABC",
                "phone": "9999999999"
            }
            """;

        when(customerService.createCustomer(any(CustomerRequest.class)))
                .thenThrow(new IllegalArgumentException("Customer already exists"));

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isConflict());

        verify(customerService, times(1)).createCustomer(any(CustomerRequest.class));
    }

    /*Test 3: Customer not found → HTTP 404
    Scenario: A client requests a customer ID that doesn't exist.

    Our service throws NoSuchElementException, which the global exception handler maps to 404.*/

    @Test
    void shouldReturn404WhenCustomerDoesNotExist() throws Exception {

        when(customerService.getCustomerById(999L))
                .thenThrow(new NoSuchElementException("Customer not found"));

        mockMvc.perform(get("/api/customers/999"))
                .andExpect(status().isNotFound());

        verify(customerService, times(1)).getCustomerById(999L);
    }
}

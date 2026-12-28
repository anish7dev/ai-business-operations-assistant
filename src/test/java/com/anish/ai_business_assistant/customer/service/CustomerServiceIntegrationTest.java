package com.anish.ai_business_assistant.customer.service;

import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import com.anish.ai_business_assistant.customer.entity.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

/*@DataJpaTest normally loads the JPA-related components, including repositories, but not your entire application service layer.*/
@DataJpaTest
/*@Import explicitly brings our real CustomerService into the test context.*/
@Import(CustomerService.class)
/*Default @DataJpaTest	Attempts to use an embedded database
Replace.NONE	Keeps your configured PostgreSQL datasource*/
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CustomerServiceIntegrationTest {

    @Autowired
    private CustomerService customerService;

    private CustomerRequest createRequest(String email) {
        return new CustomerRequest(
                "Rahul",
                email,
                "ABC",
                "9999999999"
        );
    }

    @Test
    void shouldCreateCustomerInDatabase() {

        Customer customer = customerService.createCustomer(
                createRequest("rahul@example.com")
        );

        assertNotNull(customer.getId());
        assertEquals("Rahul", customer.getName());
        assertEquals("rahul@example.com", customer.getEmail());
    }

    @Test
    void shouldPreventDuplicateCustomerEmail() {

        customerService.createCustomer(
                createRequest("rahul@example.com")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> customerService.createCustomer(
                        createRequest("rahul@example.com")
                )
        );
    }

    @Test
    void shouldRetrieveCustomerByEmail() {

        customerService.createCustomer(
                createRequest("rahul@example.com")
        );

        Customer customer =
                customerService.getCustomerByEmail("rahul@example.com");

        assertEquals("Rahul", customer.getName());
    }

    @Test
    void shouldThrowExceptionWhenCustomerDoesNotExist() {

        assertThrows(
                NoSuchElementException.class,
                () -> customerService.getCustomerById(999999L)
        );
    }
}

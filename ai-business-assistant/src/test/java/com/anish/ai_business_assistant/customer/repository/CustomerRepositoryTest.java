package com.anish.ai_business_assistant.customer.repository;

import com.anish.ai_business_assistant.customer.entity.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/*@DataJpaTest runs each test inside a transaction and rolls it back by default.*/
/*This means:
        - Test 1 inserts a customer.
        - Test 2 inserts another customer.
        - Test 3 inserts another customer.
        - After each test, its database changes are rolled back.
You don't need to manually clean up the database after every test.*/

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
public class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    private Customer createCustomer() {
        return Customer.create(
                "Rahul",
                "rahul@example.com",
                "ABC",
                "9999999999"
        );
    }

    @Test
    void shouldSaveAndRetrieveCustomer() {

        Customer customer = createCustomer();

        Customer savedCustomer = customerRepository.saveAndFlush(customer);

        assertNotNull(savedCustomer.getId());

        Optional<Customer> result =
                customerRepository.findById(savedCustomer.getId());

        assertTrue(result.isPresent());
        assertEquals("Rahul", result.get().getName());
        assertEquals("rahul@example.com", result.get().getEmail());
    }

    @Test
    void shouldFindCustomerByEmail() {

        customerRepository.saveAndFlush(createCustomer());

        Optional<Customer> result =
                customerRepository.findByEmail("rahul@example.com");

        assertTrue(result.isPresent());
        assertEquals("Rahul", result.get().getName());
    }

    @Test
    void shouldCheckIfEmailExists() {

        customerRepository.saveAndFlush(createCustomer());

        boolean exists =
                customerRepository.existsByEmail("rahul@example.com");

        assertTrue(exists);
    }

    @Test
    void shouldReturnFalseWhenEmailDoesNotExist() {

        boolean exists =
                customerRepository.existsByEmail("unknown@example.com");

        assertFalse(exists);
    }

    @Test
    void shouldSearchCustomersByName() {

        customerRepository.saveAndFlush(createCustomer());

        List<Customer> results =
                customerRepository.findByNameContainingIgnoreCase("rah");

        assertEquals(1, results.size());
        assertEquals("Rahul", results.get(0).getName());
    }
}

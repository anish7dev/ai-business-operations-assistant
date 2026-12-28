package com.anish.ai_business_assistant.customer.service;

import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceTest {


    /*Creates a fake repository.
    We don't connect to PostgreSQL. We control what the repository returns.*/
    @Mock
    private CustomerRepository customerRepository;

    /*Creates the actual CustomerService and injects the mocked repository into its constructor.
    This means we're testing the real service logic.*/
    @InjectMocks
    private CustomerService customerService;

    private Customer customer;

    @BeforeEach
    void setUp() {
        customer = Customer.create(
                "Anish Choudhary",
                "anish@example.com",
                "ABC Technologies",
                "9876543210"
        );
    }

    @Test
    void shouldCreateCustomerSuccessfully() {

        CustomerRequest request = new CustomerRequest(
                "Anish Choudhary",
                "anish@example.com",
                "ABC Technologies",
                "9876543210"
        );

        /*We're telling Mockito:
        "When the service checks whether this email exists, pretend the answer is false."
        This is called stubbing.*/

        when(customerRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(customerRepository.save(any(Customer.class)))
                .thenReturn(customer);

        Customer result = customerService.createCustomer(request);

        assertNotNull(result);
        assertEquals("Anish Choudhary", result.getName());
        assertEquals("anish@example.com", result.getEmail());

        verify(customerRepository).existsByEmail(request.email());
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void shouldThrowExceptionWhenEmailAlreadyExists() {

        CustomerRequest request = new CustomerRequest(
                "Anish Choudhary",
                "anish@example.com",
                "ABC Technologies",
                "9876543210"
        );

        when(customerRepository.existsByEmail(request.email()))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> customerService.createCustomer(request)
        );

        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void shouldReturnCustomerWhenIdExists() {

        when(customerRepository.findById(1L))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.getCustomerById(1L);

        assertNotNull(result);
        assertEquals("Anish Choudhary", result.getName());
    }

    @Test
    void shouldThrowExceptionWhenCustomerIdDoesNotExist() {

        when(customerRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> customerService.getCustomerById(99L)
        );
    }

    @Test
    void shouldReturnCustomerWhenEmailExists() {

        when(customerRepository.findByEmail("anish@example.com"))
                .thenReturn(Optional.of(customer));

        Customer result =
                customerService.getCustomerByEmail("anish@example.com");

        assertEquals("anish@example.com", result.getEmail());
    }

    @Test
    void shouldReturnAllCustomers() {

        when(customerRepository.findAll())
                .thenReturn(List.of(customer));

        List<Customer> result = customerService.getAllCustomers();

        assertEquals(1, result.size());
        assertEquals("Anish Choudhary", result.get(0).getName());
    }

    @Test
    void shouldSearchCustomersByName() {

        when(customerRepository.findByNameContainingIgnoreCase("Anish"))
                .thenReturn(List.of(customer));

        List<Customer> result =
                customerService.searchCustomersByName("Anish");

        assertEquals(1, result.size());
        assertEquals("Anish Choudhary", result.get(0).getName());
    }
}

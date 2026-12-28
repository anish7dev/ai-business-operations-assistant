package com.anish.ai_business_assistant.ai.tools;

import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

/*
What are we testing?
Test	            What it proves
Customer            exists	Customer details are formatted correctly
Multiple customers	Multiple matching records are handled
No customers	    Appropriate not-found message is returned

*/

@ExtendWith(MockitoExtension.class)
class CustomerToolsTest {

    @Mock
    private CustomerService customerService;

    @InjectMocks
    private CustomerTools customerTools;

    @Test
    void searchCustomers_shouldReturnCustomerDetails_whenCustomersExist() {

        Customer customer = mock(Customer.class);

        when(customer.getId()).thenReturn(1L);
        when(customer.getName()).thenReturn("Rahul Sharma");
        when(customer.getEmail()).thenReturn("rahul@example.com");
        when(customer.getCompany()).thenReturn("ABC Technologies");

        when(customerService.searchCustomersByName("Rahul"))
                .thenReturn(List.of(customer));

        String result = customerTools.searchCustomers("Rahul");

        assertEquals(
                "[Customer ID: 1, Name: Rahul Sharma, Email: rahul@example.com, Company: ABC Technologies]",
                result
        );

        verify(customerService).searchCustomersByName("Rahul");
    }

    @Test
    void searchCustomers_shouldReturnMultipleCustomers_whenMultipleMatchesExist() {

        Customer firstCustomer = mock(Customer.class);
        Customer secondCustomer = mock(Customer.class);

        when(firstCustomer.getId()).thenReturn(1L);
        when(firstCustomer.getName()).thenReturn("Rahul Sharma");
        when(firstCustomer.getEmail()).thenReturn("rahul@example.com");
        when(firstCustomer.getCompany()).thenReturn("ABC Technologies");

        when(secondCustomer.getId()).thenReturn(2L);
        when(secondCustomer.getName()).thenReturn("Rahul Verma");
        when(secondCustomer.getEmail()).thenReturn("rahul2@example.com");
        when(secondCustomer.getCompany()).thenReturn("XYZ Solutions");

        when(customerService.searchCustomersByName("Rahul"))
                .thenReturn(List.of(firstCustomer, secondCustomer));

        String result = customerTools.searchCustomers("Rahul");

        assertEquals(
                "[Customer ID: 1, Name: Rahul Sharma, Email: rahul@example.com, Company: ABC Technologies, " +
                        "Customer ID: 2, Name: Rahul Verma, Email: rahul2@example.com, Company: XYZ Solutions]",
                result
        );

        verify(customerService).searchCustomersByName("Rahul");
    }

    @Test
    void searchCustomers_shouldReturnNotFoundMessage_whenNoCustomersExist() {

        when(customerService.searchCustomersByName("Unknown"))
                .thenReturn(List.of());

        String result = customerTools.searchCustomers("Unknown");

        assertEquals(
                "No customers found with name: Unknown",
                result
        );

        verify(customerService).searchCustomersByName("Unknown");
    }
}
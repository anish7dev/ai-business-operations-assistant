package com.anish.ai_business_assistant.customer.service;

import com.anish.ai_business_assistant.customer.dto.CustomerRequest;
import com.anish.ai_business_assistant.customer.entity.Customer;
import com.anish.ai_business_assistant.customer.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class CustomerService {

	private final CustomerRepository customerRepository;

	public CustomerService(CustomerRepository customerRepository) {
		this.customerRepository = customerRepository;
	}

	public Customer createCustomer(CustomerRequest request) {

		if (customerRepository.existsByEmail(request.email())) {
			throw new IllegalArgumentException(
					"Customer already exists with email: " + request.email()
			);
		}

		Customer customer = Customer.create(
				request.name(),
				request.email(),
				request.company(),
				request.phone()
		);

		return customerRepository.save(customer);
	}


	public Customer getCustomerById(Long id) {
		return customerRepository.findById(id)
				.orElseThrow(() -> new NoSuchElementException("Customer not found with id " + id));
	}

	public List<Customer> getAllCustomers() {
		return customerRepository.findAll();
	}

	public Customer getCustomerByEmail(String email) {
		return customerRepository.findByEmail(email)
				.orElseThrow(() -> new NoSuchElementException("Customer not found with email " + email));
	}

	public List<Customer> searchCustomersByName(String name) {
		return customerRepository.findByNameContainingIgnoreCase(name);
	}

}

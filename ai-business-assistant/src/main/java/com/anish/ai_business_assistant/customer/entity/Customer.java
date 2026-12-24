package com.anish.ai_business_assistant.customer.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "customers")
public class Customer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, unique = true, length = 150)
	private String email;

	@Column(length = 150)
	private String company;

	@Column(length = 20)
	private String phone;

	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	protected Customer() {
	}

	// Recommended approach: Static factory method in the Entity
	// Keep the JPA constructor protected, but provide a public static factory method for controlled object creation.
	// The static factory method also gives us room to introduce construction rules later without exposing a public constructor.
	//One important distinction: The factory method doesn't make the entity immutable. We're simply controlling its creation.
	public static Customer create(
			String name,
			String email,
			String company,
			String phone) {

		Customer customer = new Customer();
		customer.setName(name);
		customer.setEmail(email);
		customer.setCompany(company);
		customer.setPhone(phone);

		return customer;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getCompany() {
		return company;
	}

	public void setCompany(String company) {
		this.company = company;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	@PrePersist
	protected void onCreate() {
		LocalDateTime now = LocalDateTime.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	protected void onUpdate() {
		this.updatedAt = LocalDateTime.now();
	}

}

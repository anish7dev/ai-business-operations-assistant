package com.anish.ai_business_assistant.common.exception;

import com.anish.ai_business_assistant.common.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);

        when(request.getRequestURI()).thenReturn("/api/customers");
    }

    @Test
    void handleNotFound_shouldReturn404_whenResourceDoesNotExist() {

        // Arrange
        NoSuchElementException exception =
                new NoSuchElementException("Customer not found");

        // Act
        ResponseEntity<ApiError> response =
                exceptionHandler.handleNotFound(exception, request);

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().status());
        assertEquals("Customer not found", response.getBody().message());
        assertEquals("/api/customers", response.getBody().path());
        assertNull(response.getBody().validationErrors());
    }

    @Test
    void handleBadRequest_shouldReturn409_whenIllegalArgumentOccurs() {

        // Arrange
        IllegalArgumentException exception =
                new IllegalArgumentException("Customer email already exists");

        // Act
        ResponseEntity<ApiError> response =
                exceptionHandler.handleBadRequest(exception, request);

        // Assert
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().status());
        assertEquals(
                "Customer email already exists",
                response.getBody().message()
        );
        assertEquals("/api/customers", response.getBody().path());
    }

    @Test
    void handleDataIntegrityViolation_shouldReturn409_whenDatabaseConstraintFails() {

        // Arrange
        DataIntegrityViolationException exception =
                new DataIntegrityViolationException("Database constraint violation");

        // Act
        ResponseEntity<ApiError> response =
                exceptionHandler.handleDataIntegrityViolation(exception, request);

        // Assert
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().status());
        assertEquals(
                "The requested operation violates a database constraint.",
                response.getBody().message()
        );
        assertEquals("/api/customers", response.getBody().path());
    }

    @Test
    void handleValidationErrors_shouldReturn400_withFieldErrors() {

        // Arrange
        BindingResult bindingResult = mock(BindingResult.class);

        FieldError nameError =
                new FieldError("customerRequest", "name", "Name is required");

        FieldError emailError =
                new FieldError("customerRequest", "email", "Email is invalid");

        when(bindingResult.getFieldErrors())
                .thenReturn(List.of(nameError, emailError));

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        when(exception.getBindingResult()).thenReturn(bindingResult);

        // Act
        ResponseEntity<ApiError> response =
                exceptionHandler.handleValidationErrors(exception, request);

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());

        assertEquals(400, response.getBody().status());
        assertEquals("Request validation failed.", response.getBody().message());

        assertNotNull(response.getBody().validationErrors());
        assertEquals(
                "Name is required",
                response.getBody().validationErrors().get("name")
        );
        assertEquals(
                "Email is invalid",
                response.getBody().validationErrors().get("email")
        );

        assertEquals("/api/customers", response.getBody().path());
    }
}
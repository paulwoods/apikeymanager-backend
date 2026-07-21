package com.paulwoods.apikeymanager.api;

import com.paulwoods.apikeymanager.application.ApplicationNotFoundException;
import com.paulwoods.apikeymanager.application.DuplicateApplicationNameException;
import com.paulwoods.apikeymanager.keyowner.DuplicateKeyOwnerEmailException;
import com.paulwoods.apikeymanager.keyowner.KeyOwnerNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Translates domain failures into RFC 9457 problem responses.
 *
 * <p>Deliberately narrow: only exceptions this application raises itself are mapped, so an
 * unexpected failure surfaces as a 500 rather than being disguised as a tidy 4xx.
 */
@RestControllerAdvice
class ApiExceptionHandler {

	@ExceptionHandler(ApplicationNotFoundException.class)
	ProblemDetail handleNotFound(ApplicationNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Application not found");
		return problem;
	}

	/** The partial unique index reported as a conflict rather than an opaque 500. */
	@ExceptionHandler(DuplicateApplicationNameException.class)
	ProblemDetail handleDuplicateName(DuplicateApplicationNameException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		problem.setTitle("Application name already in use");
		return problem;
	}

	@ExceptionHandler(KeyOwnerNotFoundException.class)
	ProblemDetail handleKeyOwnerNotFound(KeyOwnerNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Key owner not found");
		return problem;
	}

	@ExceptionHandler(DuplicateKeyOwnerEmailException.class)
	ProblemDetail handleDuplicateEmail(DuplicateKeyOwnerEmailException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		problem.setTitle("Key owner already exists");
		return problem;
	}

}

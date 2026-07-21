package com.paulwoods.apikeymanager.application;

import java.util.UUID;

/** Raised for an Application that does not exist, or that has been soft-deleted. */
public class ApplicationNotFoundException extends RuntimeException {

	public ApplicationNotFoundException(UUID id) {
		super("No live Application with id %s".formatted(id));
	}

}

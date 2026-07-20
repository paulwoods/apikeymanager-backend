package com.paulwoods.apikeymanager.application;

/** Raised when a name is already held by a live Application. */
public class DuplicateApplicationNameException extends RuntimeException {

	DuplicateApplicationNameException(String name, Throwable cause) {
		super("An Application named '%s' already exists".formatted(name), cause);
	}

}

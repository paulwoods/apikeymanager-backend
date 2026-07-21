package com.paulwoods.apikeymanager.keyowner;

/** Raised when an address is already held by a live KeyOwner of the same Application. */
public class DuplicateKeyOwnerEmailException extends RuntimeException {

	DuplicateKeyOwnerEmailException(String email, Throwable cause) {
		super("A key owner with email '%s' already exists in this application".formatted(email), cause);
	}

}

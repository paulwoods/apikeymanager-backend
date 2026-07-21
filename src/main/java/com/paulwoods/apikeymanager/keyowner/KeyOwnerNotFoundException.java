package com.paulwoods.apikeymanager.keyowner;

import java.util.UUID;

/** Raised for a KeyOwner that does not exist, is withdrawn, or belongs to another tenant. */
public class KeyOwnerNotFoundException extends RuntimeException {

	KeyOwnerNotFoundException(UUID id) {
		super("No live KeyOwner with id %s".formatted(id));
	}

}

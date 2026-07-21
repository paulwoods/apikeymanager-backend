package com.paulwoods.apikeymanager.keyowner;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

final class KeyOwnerDtos {

	private KeyOwnerDtos() {
	}

	record KeyOwnerRequest(@NotBlank @Email @Size(max = 320) String email) {
	}

	record KeyOwnerResponse(UUID id, UUID applicationId, String email, Instant dateCreated, String createdBy,
			Instant dateUpdated, String updatedBy) {

		static KeyOwnerResponse from(KeyOwner keyOwner) {
			return new KeyOwnerResponse(keyOwner.getId(), keyOwner.getApplication().getId(), keyOwner.getEmail(),
					keyOwner.getDateCreated(), keyOwner.getCreatedBy(), keyOwner.getDateUpdated(),
					keyOwner.getUpdatedBy());
		}
	}

}

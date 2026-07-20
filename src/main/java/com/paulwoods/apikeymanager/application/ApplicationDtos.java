package com.paulwoods.apikeymanager.application;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

final class ApplicationDtos {

	private ApplicationDtos() {
	}

	record ApplicationRequest(@NotBlank @Size(max = 200) String name) {
	}

	record ApplicationResponse(UUID id, String name, Instant dateCreated, String createdBy, Instant dateUpdated,
			String updatedBy) {

		static ApplicationResponse from(Application application) {
			return new ApplicationResponse(application.getId(), application.getName(), application.getDateCreated(),
					application.getCreatedBy(), application.getDateUpdated(), application.getUpdatedBy());
		}
	}

}

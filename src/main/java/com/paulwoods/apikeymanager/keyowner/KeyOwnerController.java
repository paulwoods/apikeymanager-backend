package com.paulwoods.apikeymanager.keyowner;

import java.net.URI;
import java.util.UUID;

import com.paulwoods.apikeymanager.keyowner.KeyOwnerDtos.KeyOwnerRequest;
import com.paulwoods.apikeymanager.keyowner.KeyOwnerDtos.KeyOwnerResponse;
import jakarta.validation.Valid;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Nested beneath the Application deliberately: a KeyOwner belongs to exactly one tenant,
 * so the tenant is part of its address. There is no way to ask for key owners without
 * naming an Application, which makes an accidental cross-tenant query unrepresentable.
 */
@RestController
@RequestMapping("/api/applications/{applicationId}/key-owners")
class KeyOwnerController {

	private final KeyOwnerService keyOwnerService;

	KeyOwnerController(KeyOwnerService keyOwnerService) {
		this.keyOwnerService = keyOwnerService;
	}

	@PostMapping
	ResponseEntity<KeyOwnerResponse> create(@PathVariable UUID applicationId,
			@Valid @RequestBody KeyOwnerRequest request) {
		KeyOwner created = this.keyOwnerService.create(applicationId, request.email());
		return ResponseEntity
			.created(URI.create("/api/applications/" + applicationId + "/key-owners/" + created.getId()))
			.body(KeyOwnerResponse.from(created));
	}

	@GetMapping
	PagedModel<KeyOwnerResponse> list(@PathVariable UUID applicationId, @PageableDefault(size = 20) Pageable pageable) {
		return new PagedModel<>(this.keyOwnerService.list(applicationId, pageable).map(KeyOwnerResponse::from));
	}

	@GetMapping("/{id}")
	KeyOwnerResponse get(@PathVariable UUID applicationId, @PathVariable UUID id) {
		return KeyOwnerResponse.from(this.keyOwnerService.get(applicationId, id));
	}

	/** Soft delete: the KeyOwner is withdrawn from use, not discarded. */
	@DeleteMapping("/{id}")
	ResponseEntity<Void> withdraw(@PathVariable UUID applicationId, @PathVariable UUID id) {
		this.keyOwnerService.withdraw(applicationId, id);
		return ResponseEntity.noContent().build();
	}

}

package com.paulwoods.apikeymanager.application;

import java.net.URI;
import java.util.UUID;

import com.paulwoods.apikeymanager.application.ApplicationDtos.ApplicationRequest;
import com.paulwoods.apikeymanager.application.ApplicationDtos.ApplicationResponse;
import jakarta.validation.Valid;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
class ApplicationController {

	private final ApplicationService applicationService;

	ApplicationController(ApplicationService applicationService) {
		this.applicationService = applicationService;
	}

	@PostMapping
	ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationRequest request) {
		Application created = this.applicationService.create(request.name());
		return ResponseEntity.created(URI.create("/api/applications/" + created.getId()))
			.body(ApplicationResponse.from(created));
	}

	/**
	 * Wrapped in {@link PagedModel} rather than returned as a {@code Page}: serialising
	 * {@code PageImpl} directly produces a structure Spring Data explicitly documents as
	 * unstable across versions.
	 */
	@GetMapping
	PagedModel<ApplicationResponse> list(@PageableDefault(size = 20) Pageable pageable) {
		return new PagedModel<>(this.applicationService.list(pageable).map(ApplicationResponse::from));
	}

	@GetMapping("/{id}")
	ApplicationResponse get(@PathVariable UUID id) {
		return ApplicationResponse.from(this.applicationService.get(id));
	}

	@PatchMapping("/{id}")
	ApplicationResponse rename(@PathVariable UUID id, @Valid @RequestBody ApplicationRequest request) {
		return ApplicationResponse.from(this.applicationService.rename(id, request.name()));
	}

	/** Soft delete: the Application is withdrawn from use, not discarded. */
	@DeleteMapping("/{id}")
	ResponseEntity<Void> delete(@PathVariable UUID id) {
		this.applicationService.softDelete(id);
		return ResponseEntity.noContent().build();
	}

}

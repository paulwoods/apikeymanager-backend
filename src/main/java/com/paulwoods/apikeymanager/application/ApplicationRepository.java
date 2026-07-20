package com.paulwoods.apikeymanager.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

	/**
	 * Soft-deleted Applications are withdrawn from use, so every read path filters them
	 * out. Reaching for the inherited {@code findAll} / {@code findById} would expose
	 * them.
	 */
	Page<Application> findAllByDeletedAtIsNull(Pageable pageable);

	Optional<Application> findByIdAndDeletedAtIsNull(UUID id);

}

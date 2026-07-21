package com.paulwoods.apikeymanager.keyowner;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KeyOwnerRepository extends JpaRepository<KeyOwner, UUID> {

	Page<KeyOwner> findAllByApplicationIdAndDeletedAtIsNull(UUID applicationId, Pageable pageable);

	/**
	 * Scoped by application as well as id, so a KeyOwner can never be reached through the
	 * wrong tenant's URL.
	 */
	Optional<KeyOwner> findByIdAndApplicationIdAndDeletedAtIsNull(UUID id, UUID applicationId);

	/**
	 * Loaded as entities rather than updated in bulk so JPA auditing still stamps
	 * {@code date_updated} / {@code updated_by}. A bulk JPQL update bypasses the listener
	 * and would silently leave the audit trail stale.
	 *
	 * <p>Fine at the expected scale — key owners per application number in the tens.
	 */
	List<KeyOwner> findAllByApplicationIdAndDeletedAtIsNull(UUID applicationId);

}

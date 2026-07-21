package com.paulwoods.apikeymanager.keyowner;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.paulwoods.apikeymanager.application.Application;
import com.paulwoods.apikeymanager.application.ApplicationNotFoundException;
import com.paulwoods.apikeymanager.application.ApplicationRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Depends on {@link ApplicationRepository} rather than the Application service, because
 * the Application service depends on this one to cascade withdrawals. Going through the
 * repository keeps the bean graph acyclic.
 */
@Service
public class KeyOwnerService {

	private final KeyOwnerRepository keyOwners;

	private final ApplicationRepository applications;

	KeyOwnerService(KeyOwnerRepository keyOwners, ApplicationRepository applications) {
		this.keyOwners = keyOwners;
		this.applications = applications;
	}

	/** A withdrawn Application accepts no new KeyOwners; it reads as absent. */
	private Application liveApplication(UUID applicationId) {
		return this.applications.findByIdAndDeletedAtIsNull(applicationId)
			.orElseThrow(() -> new ApplicationNotFoundException(applicationId));
	}

	@Transactional
	public KeyOwner create(UUID applicationId, String email) {
		Application application = liveApplication(applicationId);
		try {
			return this.keyOwners.saveAndFlush(new KeyOwner(application, email));
		}
		catch (DataIntegrityViolationException ex) {
			// uq_key_owner_application_email_live is the only unique constraint on this
			// table besides the primary key, whose value we generate.
			throw new DuplicateKeyOwnerEmailException(email, ex);
		}
	}

	@Transactional(readOnly = true)
	public Page<KeyOwner> list(UUID applicationId, Pageable pageable) {
		liveApplication(applicationId);
		return this.keyOwners.findAllByApplicationIdAndDeletedAtIsNull(applicationId, pageable);
	}

	@Transactional(readOnly = true)
	public KeyOwner get(UUID applicationId, UUID id) {
		liveApplication(applicationId);
		return this.keyOwners.findByIdAndApplicationIdAndDeletedAtIsNull(id, applicationId)
			.orElseThrow(() -> new KeyOwnerNotFoundException(id));
	}

	@Transactional
	public void withdraw(UUID applicationId, UUID id) {
		KeyOwner keyOwner = get(applicationId, id);
		keyOwner.softDelete(Instant.now());
		this.keyOwners.save(keyOwner);
	}

	/**
	 * Withdraws every live KeyOwner of an Application, called from the Application
	 * service inside its transaction so the whole cascade commits or rolls back together
	 * (ADR-0003).
	 *
	 * <p>Entities are loaded and mutated rather than updated in bulk so JPA auditing still
	 * stamps {@code date_updated} / {@code updated_by} — a bulk JPQL update bypasses the
	 * listener and leaves the audit trail stale.
	 */
	@Transactional
	public void withdrawAllForApplication(UUID applicationId, Instant at) {
		List<KeyOwner> live = this.keyOwners.findAllByApplicationIdAndDeletedAtIsNull(applicationId);
		live.forEach((keyOwner) -> keyOwner.softDelete(at));
		this.keyOwners.saveAll(live);
	}

}

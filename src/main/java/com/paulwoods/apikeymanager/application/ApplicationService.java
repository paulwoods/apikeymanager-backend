package com.paulwoods.apikeymanager.application;

import java.time.Instant;
import java.util.UUID;

import com.paulwoods.apikeymanager.keyowner.KeyOwnerService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

	private final ApplicationRepository applications;

	private final KeyOwnerService keyOwners;

	ApplicationService(ApplicationRepository applications, KeyOwnerService keyOwners) {
		this.applications = applications;
		this.keyOwners = keyOwners;
	}

	/**
	 * Uniqueness is left to the partial unique index and the violation translated, rather
	 * than checked with a preceding read. A read-then-write check races: two concurrent
	 * creations of the same name would both find nothing and both proceed.
	 */
	@Transactional
	public Application create(String name) {
		try {
			return this.applications.saveAndFlush(new Application(name));
		}
		catch (DataIntegrityViolationException ex) {
			// uq_application_name_live is the only unique constraint on this table
			// besides the primary key, whose value we generate.
			throw new DuplicateApplicationNameException(name, ex);
		}
	}

	@Transactional(readOnly = true)
	public Page<Application> list(Pageable pageable) {
		return this.applications.findAllByDeletedAtIsNull(pageable);
	}

	@Transactional(readOnly = true)
	public Application get(UUID id) {
		return this.applications.findByIdAndDeletedAtIsNull(id)
			.orElseThrow(() -> new ApplicationNotFoundException(id));
	}

	@Transactional
	public Application rename(UUID id, String name) {
		Application application = get(id);
		application.setName(name);
		try {
			return this.applications.saveAndFlush(application);
		}
		catch (DataIntegrityViolationException ex) {
			throw new DuplicateApplicationNameException(name, ex);
		}
	}

	/**
	 * Withdraws an Application from use, retaining its history, and cascades to every
	 * KeyOwner beneath it in this same transaction (ADR-0003).
	 *
	 * <p>Cascading on write is what keeps verification a single indexed lookup: no read
	 * path ever has to join upwards to check whether a parent was withdrawn. The whole
	 * cascade commits or rolls back together — a partial withdrawal would leave an
	 * Application alive with some of its owners already gone.
	 *
	 * <p>Because revocation is terminal, restoring this Application later will not
	 * restore what the cascade withdrew.
	 */
	@Transactional
	public void softDelete(UUID id) {
		Application application = get(id);
		Instant withdrawnAt = Instant.now();

		this.keyOwners.withdrawAllForApplication(id, withdrawnAt);

		application.softDelete(withdrawnAt);
		this.applications.save(application);
	}

}

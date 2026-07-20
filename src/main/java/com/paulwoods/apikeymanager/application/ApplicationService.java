package com.paulwoods.apikeymanager.application;

import java.time.Instant;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

	private final ApplicationRepository applications;

	ApplicationService(ApplicationRepository applications) {
		this.applications = applications;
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
	 * Withdraws an Application from use, retaining its history.
	 *
	 * <p>Once ApiKey exists this must also revoke every key beneath it, in this same
	 * transaction, so that verification never has to check the parent chain.
	 */
	@Transactional
	public void softDelete(UUID id) {
		Application application = get(id);
		application.softDelete(Instant.now());
		this.applications.save(application);
	}

}

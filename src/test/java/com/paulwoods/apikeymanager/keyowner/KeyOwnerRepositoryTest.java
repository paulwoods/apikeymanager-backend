package com.paulwoods.apikeymanager.keyowner;

import java.time.Instant;

import com.paulwoods.apikeymanager.TestcontainersConfiguration;
import com.paulwoods.apikeymanager.application.Application;
import com.paulwoods.apikeymanager.application.ApplicationRepository;
import com.paulwoods.apikeymanager.application.ApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Persistence behaviour of {@link KeyOwner}, including the cascade that ADR-0003 relies
 * on to keep verification free of joins.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class KeyOwnerRepositoryTest {

	@Autowired
	private KeyOwnerRepository keyOwners;

	@Autowired
	private ApplicationRepository applications;

	@Autowired
	private ApplicationService applicationService;

	@BeforeEach
	void clearTables() {
		this.keyOwners.deleteAll();
		this.applications.deleteAll();
	}

	private Application application(String name) {
		return this.applications.save(new Application(name));
	}

	@Test
	void assignsATimeOrderedIdentifierOnPersist() {
		KeyOwner saved = this.keyOwners.save(new KeyOwner(application("Billing"), "alice@corp.com"));

		assertThat(saved.getId().version()).isEqualTo(7);
		assertThat(saved.getCreatedBy()).isNotBlank();
	}

	/** Two live KeyOwners in one Application cannot share an address. */
	@Test
	void rejectsADuplicateEmailWithinAnApplication() {
		Application billing = application("Billing");
		this.keyOwners.save(new KeyOwner(billing, "alice@corp.com"));

		assertThatThrownBy(() -> this.keyOwners.saveAndFlush(new KeyOwner(billing, "alice@corp.com")))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	/**
	 * Uniqueness is scoped to the tenant, not global. The same person legitimately holds
	 * keys in several Applications; a global constraint would make that impossible.
	 */
	@Test
	void allowsTheSameEmailInADifferentApplication() {
		this.keyOwners.save(new KeyOwner(application("Billing"), "alice@corp.com"));

		assertThatCode(() -> this.keyOwners.saveAndFlush(new KeyOwner(application("Reporting"), "alice@corp.com")))
			.doesNotThrowAnyException();
	}

	@Test
	void allowsReusingTheEmailOfAWithdrawnKeyOwner() {
		Application billing = application("Billing");
		KeyOwner original = this.keyOwners.save(new KeyOwner(billing, "alice@corp.com"));
		original.softDelete(Instant.now());
		this.keyOwners.saveAndFlush(original);

		assertThatCode(() -> this.keyOwners.saveAndFlush(new KeyOwner(billing, "alice@corp.com")))
			.doesNotThrowAnyException();
	}

	/**
	 * ADR-0003: withdrawing an Application withdraws its KeyOwners in the same
	 * transaction, so no read path ever has to check the parent chain.
	 */
	@Test
	void withdrawingAnApplicationCascadesToItsKeyOwners() {
		Application billing = application("Billing");
		this.keyOwners.save(new KeyOwner(billing, "alice@corp.com"));
		this.keyOwners.save(new KeyOwner(billing, "bob@corp.com"));

		this.applicationService.softDelete(billing.getId());

		assertThat(this.keyOwners.findAll()).isNotEmpty().allSatisfy((owner) -> assertThat(owner.isDeleted()).isTrue());
	}

	/** The cascade must not reach across tenants. */
	@Test
	void withdrawingAnApplicationLeavesOtherApplicationsKeyOwnersAlone() {
		Application billing = application("Billing");
		Application reporting = application("Reporting");
		this.keyOwners.save(new KeyOwner(billing, "alice@corp.com"));
		KeyOwner untouched = this.keyOwners.save(new KeyOwner(reporting, "carol@corp.com"));

		this.applicationService.softDelete(billing.getId());

		assertThat(this.keyOwners.findById(untouched.getId()).orElseThrow().isDeleted()).isFalse();
	}

}

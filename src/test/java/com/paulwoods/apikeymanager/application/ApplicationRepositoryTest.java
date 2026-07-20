package com.paulwoods.apikeymanager.application;

import java.time.Instant;

import com.paulwoods.apikeymanager.TestcontainersConfiguration;
import com.paulwoods.apikeymanager.config.JpaAuditingConfiguration;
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
 * Persistence behaviour of {@link Application}.
 *
 * <p>These run against real PostgreSQL rather than an embedded database because the
 * behaviour under test is a partial unique index, which no other engine here enforces.
 * On H2 the uniqueness assertions would pass vacuously.
 *
 * <p>Deliberately not {@code @Transactional}: a rolled-back test transaction makes
 * constraint-violation assertions harder to reason about, since the first violation
 * poisons the transaction for everything after it. Each test commits and cleans up.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ApplicationRepositoryTest {

	@Autowired
	private ApplicationRepository applications;

	@BeforeEach
	void clearApplications() {
		this.applications.deleteAll();
	}

	@Test
	void assignsATimeOrderedIdentifierOnPersist() {
		Application saved = this.applications.save(new Application("Billing"));

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getId().version())
			.as("ids must be UUIDv7 — @UuidGenerator(style = TIME) would yield version 1")
			.isEqualTo(7);
	}

	@Test
	void populatesAuditFieldsOnCreate() {
		Application saved = this.applications.save(new Application("Billing"));

		assertThat(saved.getDateCreated()).isNotNull();
		assertThat(saved.getDateUpdated()).isNotNull();
		assertThat(saved.getCreatedBy()).isEqualTo(JpaAuditingConfiguration.STUB_OPERATOR);
		assertThat(saved.getUpdatedBy()).isEqualTo(JpaAuditingConfiguration.STUB_OPERATOR);
	}

	/**
	 * Two live Applications sharing a name makes an operator picking one from a dropdown
	 * a coin toss. Enforced by a partial unique index, not by a read-then-write check,
	 * which would race under concurrent creation.
	 */
	@Test
	void rejectsASecondLiveApplicationWithTheSameName() {
		this.applications.save(new Application("Billing"));

		assertThatThrownBy(() -> this.applications.saveAndFlush(new Application("Billing")))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	/**
	 * The reason uniqueness is enforced by a <em>partial</em> index. A plain UNIQUE
	 * constraint counts soft-deleted rows, so a withdrawn Application would reserve its
	 * name forever — and the operator would be told the name is taken while looking at a
	 * list that does not contain it.
	 */
	@Test
	void allowsReusingTheNameOfASoftDeletedApplication() {
		Application original = this.applications.save(new Application("Billing"));
		original.softDelete(Instant.now());
		this.applications.saveAndFlush(original);

		assertThatCode(() -> this.applications.saveAndFlush(new Application("Billing")))
			.doesNotThrowAnyException();
	}

	/** Soft delete withdraws an Application from use without discarding its history. */
	@Test
	void softDeleteMarksTheRowWithoutRemovingIt() {
		Application saved = this.applications.save(new Application("Billing"));
		saved.softDelete(Instant.now());
		this.applications.saveAndFlush(saved);

		Application reloaded = this.applications.findById(saved.getId()).orElseThrow();
		assertThat(reloaded.isDeleted()).isTrue();
		assertThat(reloaded.getDeletedAt()).isNotNull();
		assertThat(reloaded.getName()).isEqualTo("Billing");
	}

}

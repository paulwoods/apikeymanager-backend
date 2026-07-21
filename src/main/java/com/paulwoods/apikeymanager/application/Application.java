package com.paulwoods.apikeymanager.application;

import java.time.Instant;
import java.util.UUID;

import com.paulwoods.apikeymanager.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.UuidGenerator;

/**
 * A customer system that consumes the API — the unit of tenancy.
 *
 * <p>Withdrawn from use by soft delete rather than removal, so its history survives.
 */
@Entity
@Table(name = "application")
public class Application extends AuditableEntity {

	/**
	 * {@code VERSION_7}, not {@code TIME}: the latter is UUIDv1. Version 7 is
	 * time-ordered, so inserts land near the right edge of the index instead of
	 * scattering across it.
	 */
	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	private UUID id;

	@Column(nullable = false)
	private String name;

	/** Non-null once withdrawn from use. Uniqueness of {@link #name} applies only while null. */
	@Column(name = "deleted_at")
	private Instant deletedAt;

	protected Application() {
		// for JPA
	}

	public Application(String name) {
		this.name = name;
	}

	public UUID getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public Instant getDeletedAt() {
		return this.deletedAt;
	}

	public boolean isDeleted() {
		return this.deletedAt != null;
	}

	public void softDelete(Instant deletedAt) {
		this.deletedAt = deletedAt;
	}

}

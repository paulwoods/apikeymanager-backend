package com.paulwoods.apikeymanager.application;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.UuidGenerator;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * A customer system that consumes the API — the unit of tenancy.
 *
 * <p>Withdrawn from use by soft delete rather than removal, so its history survives.
 */
@Entity
@Table(name = "application")
@EntityListeners(AuditingEntityListener.class)
public class Application {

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

	@CreatedDate
	@Column(name = "date_created", nullable = false, updatable = false)
	private Instant dateCreated;

	@CreatedBy
	@Column(name = "created_by", nullable = false, updatable = false)
	private String createdBy;

	@LastModifiedDate
	@Column(name = "date_updated", nullable = false)
	private Instant dateUpdated;

	@LastModifiedBy
	@Column(name = "updated_by", nullable = false)
	private String updatedBy;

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

	public Instant getDateCreated() {
		return this.dateCreated;
	}

	public String getCreatedBy() {
		return this.createdBy;
	}

	public Instant getDateUpdated() {
		return this.dateUpdated;
	}

	public String getUpdatedBy() {
		return this.updatedBy;
	}

}

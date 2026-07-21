package com.paulwoods.apikeymanager.common;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * The audit columns every table carries.
 *
 * <p>The {@code _by} columns hold the acting Operator's identity as plain text, never a
 * foreign key, so that removing a person cannot break the audit trail.
 *
 * <p>Soft deletion is deliberately <em>not</em> here. Application and KeyOwner are
 * withdrawn by soft delete; an ApiKey is revoked, terminally, and must never acquire a
 * {@code deleted_at} column — see ADR-0002.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity {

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

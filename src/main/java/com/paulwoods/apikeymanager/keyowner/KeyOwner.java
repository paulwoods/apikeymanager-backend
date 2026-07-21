package com.paulwoods.apikeymanager.keyowner;

import java.time.Instant;
import java.util.UUID;

import com.paulwoods.apikeymanager.application.Application;
import com.paulwoods.apikeymanager.common.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.UuidGenerator;

/**
 * The subject an ApiKey is issued to, scoped to one Application.
 *
 * <p>A data record only: a KeyOwner never authenticates and never signs in. The human who
 * manages keys is an Operator, and appears only in the audit columns.
 */
@Entity
@Table(name = "key_owner")
public class KeyOwner extends AuditableEntity {

	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "application_id", nullable = false)
	private Application application;

	@Column(nullable = false)
	private String email;

	/** Non-null once withdrawn. Uniqueness of {@link #email} applies only while null. */
	@Column(name = "deleted_at")
	private Instant deletedAt;

	protected KeyOwner() {
		// for JPA
	}

	public KeyOwner(Application application, String email) {
		this.application = application;
		this.email = email;
	}

	public UUID getId() {
		return this.id;
	}

	public Application getApplication() {
		return this.application;
	}

	public String getEmail() {
		return this.email;
	}

	public void setEmail(String email) {
		this.email = email;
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

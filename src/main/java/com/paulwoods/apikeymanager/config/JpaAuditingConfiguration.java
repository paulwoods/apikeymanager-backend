package com.paulwoods.apikeymanager.config;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Populates the {@code date_created} / {@code created_by} / {@code date_updated} /
 * {@code updated_by} columns carried by every table.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfiguration {

	/**
	 * Identity written to the {@code _by} audit columns while authentication is stubbed.
	 * Deliberately conspicuous: if this string ever appears in a deployed environment's
	 * audit trail, it means the application is running with no real Operator identity.
	 */
	public static final String STUB_OPERATOR = "STUB-OPERATOR-AUTH-NOT-WIRED";

	/**
	 * <strong>Temporary.</strong> Replaced when Keycloak is wired, at which point this
	 * returns the authenticated Operator's subject claim from the security context.
	 * Until then every row is attributed to {@link #STUB_OPERATOR}.
	 *
	 * <p>This is the seam the design calls out: the application must not be deployed
	 * while this implementation is in place.
	 */
	@Bean
	AuditorAware<String> auditorAware() {
		return () -> Optional.of(STUB_OPERATOR);
	}

}

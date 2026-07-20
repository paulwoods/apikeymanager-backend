package com.paulwoods.apikeymanager;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Scaffold smoke test: proves the context starts against a real PostgreSQL instance with
 * Flyway in charge of the schema.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ApikeymanagerBackendApplicationTests {

	@Autowired
	private DataSource dataSource;

	/**
	 * Guards against the quietest scaffold failure there is: falling back to an embedded
	 * database. Every constraint this project leans on — partial unique indexes above all
	 * — is PostgreSQL-specific and would pass vacuously on H2.
	 */
	@Test
	void runsAgainstRealPostgres() throws Exception {
		try (var connection = dataSource.getConnection()) {
			assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
		}
	}

	/**
	 * Flyway creates its schema history table on first migrate. Its presence proves
	 * migrations actually ran rather than being silently skipped.
	 */
	@Test
	void flywayOwnsTheSchema() throws Exception {
		try (var connection = dataSource.getConnection();
				var tables = connection.getMetaData().getTables(null, null, "flyway_schema_history", null)) {
			assertThat(tables.next())
				.as("flyway_schema_history should exist once Flyway has migrated")
				.isTrue();
		}
	}

}

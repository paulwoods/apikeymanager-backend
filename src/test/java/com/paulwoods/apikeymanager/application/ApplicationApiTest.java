package com.paulwoods.apikeymanager.application;

import java.time.Instant;

import com.paulwoods.apikeymanager.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HTTP behaviour of the Application endpoints, exercised against real PostgreSQL so that
 * database-enforced rules surface as the status codes callers actually receive.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ApplicationApiTest {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private ApplicationRepository applications;

	@BeforeEach
	void clearApplications() {
		this.applications.deleteAll();
	}

	private static String nameBody(String name) {
		return "{\"name\":\"%s\"}".formatted(name);
	}

	@Test
	void createsAnApplication() {
		assertThat(this.mvc.post()
			.uri("/api/applications")
			.contentType(MediaType.APPLICATION_JSON)
			.content(nameBody("Billing")))
			.hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.extractingPath("$.name")
			.isEqualTo("Billing");
	}

	/**
	 * Framework-raised validation failures must answer in the same RFC 9457 shape as
	 * domain failures, so a caller has one error format to handle rather than two.
	 */
	@Test
	void rejectsABlankName() {
		assertThat(this.mvc.post()
			.uri("/api/applications")
			.contentType(MediaType.APPLICATION_JSON)
			.content(nameBody("   ")))
			.hasStatus(HttpStatus.BAD_REQUEST)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
	}

	/** The partial unique index surfaced to the caller as a 409 rather than a 500. */
	@Test
	void rejectsADuplicateLiveNameWithConflict() {
		this.applications.save(new Application("Billing"));

		assertThat(this.mvc.post()
			.uri("/api/applications")
			.contentType(MediaType.APPLICATION_JSON)
			.content(nameBody("Billing")))
			.hasStatus(HttpStatus.CONFLICT)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON)
			.bodyJson()
			.extractingPath("$.title")
			.isEqualTo("Application name already in use");
	}

	@Test
	void allowsTheNameOfASoftDeletedApplication() {
		Application withdrawn = this.applications.save(new Application("Billing"));
		withdrawn.softDelete(Instant.now());
		this.applications.saveAndFlush(withdrawn);

		assertThat(this.mvc.post()
			.uri("/api/applications")
			.contentType(MediaType.APPLICATION_JSON)
			.content(nameBody("Billing")))
			.hasStatus(HttpStatus.CREATED);
	}

	@Test
	void listsOnlyLiveApplications() {
		this.applications.save(new Application("Billing"));
		Application withdrawn = this.applications.save(new Application("Reporting"));
		withdrawn.softDelete(Instant.now());
		this.applications.saveAndFlush(withdrawn);

		assertThat(this.mvc.get().uri("/api/applications")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.content..name")
			.asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.list(String.class))
			.containsExactly("Billing");
	}

	/**
	 * Pins the PagedModel envelope the frontend decodes. Returning a bare array, or
	 * letting the wrapper change shape, would break the UI while every other test here
	 * stayed green.
	 */
	@Test
	void listsInsideAPagedModelEnvelope() {
		this.applications.save(new Application("Billing"));

		MvcTestResult result = this.mvc.get().uri("/api/applications").exchange();

		assertThat(result).hasStatusOk().bodyJson().extractingPath("$.content[0].name").isEqualTo("Billing");
		assertThat(result).bodyJson().extractingPath("$.page.totalElements").isEqualTo(1);
	}

	@Test
	void fetchesAnApplicationById() {
		Application saved = this.applications.save(new Application("Billing"));

		assertThat(this.mvc.get().uri("/api/applications/{id}", saved.getId())).hasStatusOk()
			.bodyJson()
			.extractingPath("$.name")
			.isEqualTo("Billing");
	}

	@Test
	void reportsUnknownApplicationAsNotFound() {
		assertThat(this.mvc.get().uri("/api/applications/{id}", java.util.UUID.randomUUID()))
			.hasStatus(HttpStatus.NOT_FOUND);
	}

	/** A withdrawn Application is gone as far as the API is concerned. */
	@Test
	void reportsSoftDeletedApplicationAsNotFound() {
		Application withdrawn = this.applications.save(new Application("Billing"));
		withdrawn.softDelete(Instant.now());
		this.applications.saveAndFlush(withdrawn);

		assertThat(this.mvc.get().uri("/api/applications/{id}", withdrawn.getId()))
			.hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void renamesAnApplication() {
		Application saved = this.applications.save(new Application("Billing"));

		assertThat(this.mvc.patch()
			.uri("/api/applications/{id}", saved.getId())
			.contentType(MediaType.APPLICATION_JSON)
			.content(nameBody("Invoicing")))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.name")
			.isEqualTo("Invoicing");
	}

	/** Renaming onto a name a live Application already holds is the same conflict as creating one. */
	@Test
	void renameRejectsANameHeldByAnotherLiveApplication() {
		this.applications.save(new Application("Billing"));
		Application other = this.applications.save(new Application("Reporting"));

		assertThat(this.mvc.patch()
			.uri("/api/applications/{id}", other.getId())
			.contentType(MediaType.APPLICATION_JSON)
			.content(nameBody("Billing")))
			.hasStatus(HttpStatus.CONFLICT);
	}

	/** Deletion is soft: the row survives so its history does. */
	@Test
	void deleteWithdrawsWithoutDiscardingTheRow() {
		Application saved = this.applications.save(new Application("Billing"));

		assertThat(this.mvc.delete().uri("/api/applications/{id}", saved.getId()))
			.hasStatus(HttpStatus.NO_CONTENT);

		Application reloaded = this.applications.findById(saved.getId()).orElseThrow();
		assertThat(reloaded.isDeleted()).isTrue();
	}

}

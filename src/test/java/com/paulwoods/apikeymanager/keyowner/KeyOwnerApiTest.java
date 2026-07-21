package com.paulwoods.apikeymanager.keyowner;

import java.util.UUID;

import com.paulwoods.apikeymanager.TestcontainersConfiguration;
import com.paulwoods.apikeymanager.application.Application;
import com.paulwoods.apikeymanager.application.ApplicationRepository;
import com.paulwoods.apikeymanager.application.ApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;

/** HTTP behaviour of the KeyOwner endpoints, which are nested beneath their Application. */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class KeyOwnerApiTest {

	@Autowired
	private MockMvcTester mvc;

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

	private static String emailBody(String email) {
		return "{\"email\":\"%s\"}".formatted(email);
	}

	private static String uri(UUID applicationId) {
		return "/api/applications/" + applicationId + "/key-owners";
	}

	@Test
	void createsAKeyOwner() {
		Application billing = application("Billing");

		assertThat(this.mvc.post()
			.uri(uri(billing.getId()))
			.contentType(MediaType.APPLICATION_JSON)
			.content(emailBody("alice@corp.com")))
			.hasStatus(HttpStatus.CREATED)
			.bodyJson()
			.extractingPath("$.email")
			.isEqualTo("alice@corp.com");
	}

	@Test
	void rejectsAMalformedEmail() {
		Application billing = application("Billing");

		assertThat(this.mvc.post()
			.uri(uri(billing.getId()))
			.contentType(MediaType.APPLICATION_JSON)
			.content(emailBody("not-an-email")))
			.hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void rejectsADuplicateEmailWithinTheApplication() {
		Application billing = application("Billing");
		this.keyOwners.save(new KeyOwner(billing, "alice@corp.com"));

		assertThat(this.mvc.post()
			.uri(uri(billing.getId()))
			.contentType(MediaType.APPLICATION_JSON)
			.content(emailBody("alice@corp.com")))
			.hasStatus(HttpStatus.CONFLICT)
			.hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
	}

	/** Tenancy: the same person may hold keys in more than one Application. */
	@Test
	void allowsTheSameEmailInADifferentApplication() {
		this.keyOwners.save(new KeyOwner(application("Billing"), "alice@corp.com"));
		Application reporting = application("Reporting");

		assertThat(this.mvc.post()
			.uri(uri(reporting.getId()))
			.contentType(MediaType.APPLICATION_JSON)
			.content(emailBody("alice@corp.com")))
			.hasStatus(HttpStatus.CREATED);
	}

	/** Tenant isolation: a listing must never leak another Application's owners. */
	@Test
	void listsOnlyTheOwnersOfTheGivenApplication() {
		Application billing = application("Billing");
		this.keyOwners.save(new KeyOwner(billing, "alice@corp.com"));
		this.keyOwners.save(new KeyOwner(application("Reporting"), "carol@corp.com"));

		assertThat(this.mvc.get().uri(uri(billing.getId()))).hasStatusOk()
			.bodyJson()
			.extractingPath("$.content..email")
			.asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.list(String.class))
			.containsExactly("alice@corp.com");
	}

	/** A KeyOwner must not be reachable through another tenant's URL. */
	@Test
	void refusesToFetchAKeyOwnerThroughTheWrongApplication() {
		KeyOwner alice = this.keyOwners.save(new KeyOwner(application("Billing"), "alice@corp.com"));
		Application reporting = application("Reporting");

		assertThat(this.mvc.get().uri(uri(reporting.getId()) + "/" + alice.getId()))
			.hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void reportsAWithdrawnApplicationAsNotFound() {
		Application billing = application("Billing");
		this.applicationService.softDelete(billing.getId());

		assertThat(this.mvc.get().uri(uri(billing.getId()))).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void withdrawsAKeyOwner() {
		Application billing = application("Billing");
		KeyOwner alice = this.keyOwners.save(new KeyOwner(billing, "alice@corp.com"));

		assertThat(this.mvc.delete().uri(uri(billing.getId()) + "/" + alice.getId()))
			.hasStatus(HttpStatus.NO_CONTENT);

		assertThat(this.keyOwners.findById(alice.getId()).orElseThrow().isDeleted()).isTrue();
	}

}

package com.paulwoods.apikeymanager;

import org.springframework.boot.SpringApplication;

public class TestApikeymanagerBackendApplication {

	public static void main(String[] args) {
		SpringApplication.from(ApikeymanagerBackendApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

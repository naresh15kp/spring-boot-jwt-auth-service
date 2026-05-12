package com.expert.inventory.identity;

import org.springframework.boot.SpringApplication;

public class TestInventoryIdentityServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(InventoryIdentityServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

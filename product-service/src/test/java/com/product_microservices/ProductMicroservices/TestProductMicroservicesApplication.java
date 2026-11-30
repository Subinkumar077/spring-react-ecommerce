package com.product_microservices.ProductMicroservices;

import org.springframework.boot.SpringApplication;

public class TestProductMicroservicesApplication {

	public static void main(String[] args) {
		SpringApplication.from(ProductMicroservicesApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}

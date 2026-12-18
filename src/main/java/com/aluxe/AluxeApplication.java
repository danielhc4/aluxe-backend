package com.aluxe;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AluxeApplication {

	public static void main(String[] args) {
		SpringApplication.run(AluxeApplication.class, args);
	}

}

package com.danny.oddstracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OddstrackerApplication {

	public static void main(String[] args) {
		SpringApplication.run(OddstrackerApplication.class, args);
	}

}
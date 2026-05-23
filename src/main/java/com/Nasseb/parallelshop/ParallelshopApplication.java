package com.Nasseb.parallelshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ParallelshopApplication {

	public static void main(String[] args) {
		SpringApplication.run(ParallelshopApplication.class, args);
	}
}
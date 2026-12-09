package com.sentinelabank;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SentinelabankApplication {

	public static void main(String[] args) {
		SpringApplication.run(SentinelabankApplication.class, args);
	}

}

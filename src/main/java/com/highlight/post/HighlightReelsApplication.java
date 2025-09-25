package com.highlight.post;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

//@OpenAPIDefinition
@SpringBootApplication
@EnableScheduling
@EnableMongoRepositories
public class HighlightReelsApplication {

	public static void main(String[] args) {
		SpringApplication.run(HighlightReelsApplication.class, args);
	}

}

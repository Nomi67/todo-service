package com.simple.systems.todo_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class TodoServiceApplication {

    public static void main(String[] args) {
		SpringApplication.run(TodoServiceApplication.class, args);
	}

}

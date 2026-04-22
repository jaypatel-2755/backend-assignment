package com.grid07.assignment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class BackendAssignmentApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendAssignmentApplication.class, args);
    }
}

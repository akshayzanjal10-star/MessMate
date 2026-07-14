package com.messmate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class MessMateApplication {

    public static void main(String[] args) {
        SpringApplication.run(MessMateApplication.class, args);
    }

    @Bean
    CommandLineRunner run() {
        return args -> {

            System.out.println("====================================");
            System.out.println("   MESSMATE APPLICATION STARTED");
            System.out.println("====================================");
            System.out.println("Application Running Successfully");
            System.out.println("Open Browser:");
            System.out.println("http://localhost:8080/");
            System.out.println("====================================");

        };
    }
}
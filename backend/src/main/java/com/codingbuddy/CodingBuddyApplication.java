package com.codingbuddy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CodingBuddyApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodingBuddyApplication.class, args);
    }
}

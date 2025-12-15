package com.example.cryptofullstack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class CryptoFullstackApplication {
    public static void main(String[] args) {
        SpringApplication.run(CryptoFullstackApplication.class, args);
    }
}



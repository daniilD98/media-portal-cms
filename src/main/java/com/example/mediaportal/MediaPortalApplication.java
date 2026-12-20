package com.example.mediaportal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
@ConfigurationPropertiesScan
public class MediaPortalApplication {

    public static void main(String[] args) {
        SpringApplication.run(MediaPortalApplication.class, args);
    }
}

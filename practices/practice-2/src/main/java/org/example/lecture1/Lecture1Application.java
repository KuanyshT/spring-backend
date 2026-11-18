package org.example.lecture1;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class Lecture1Application {

    public static void main(String[] args) {
        SpringApplication.run(Lecture1Application.class, args);
    }

}

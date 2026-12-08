package ru.vniim.lk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LkApplication {

    public static void main(String[] args) {
        SpringApplication.run(LkApplication.class, args);
    }
}

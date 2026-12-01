package com.makerly;

import com.makerly.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class MakerlyApplication {

    public static void main(String[] args) {
        SpringApplication.run(MakerlyApplication.class, args);
    }
}

package com.netguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NetguardApplication {

    public static void main(String[] args) {
        SpringApplication.run(NetguardApplication.class, args);
    }
}

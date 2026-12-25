package com.clinicwaiting;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

@OpenAPIDefinition(info = @Info(title = "Clinic waiting API", version = "1",
        description = "Patients check today's waiting time, and clinic staff change it."))
@SpringBootApplication
@ConfigurationPropertiesScan
public class ClinicWaitingApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClinicWaitingApplication.class, args);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}

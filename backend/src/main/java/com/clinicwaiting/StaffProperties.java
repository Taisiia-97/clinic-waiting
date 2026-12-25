package com.clinicwaiting;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The shared worker account. */
@ConfigurationProperties("staff")
public record StaffProperties(String username, String passwordHash) {
}

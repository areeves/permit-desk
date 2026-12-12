package io.github.areeves.permitdesk.identity;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Seeded accounts for local demos. Defaults live in application.yaml. */
@Validated
@ConfigurationProperties("app.demo-users")
record DemoUsersProperties(boolean enabled, @NotBlank String password) {}

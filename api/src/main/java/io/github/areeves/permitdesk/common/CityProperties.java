package io.github.areeves.permitdesk.common;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** The fictional city. The default lives in application.yaml. */
@Validated
@ConfigurationProperties("app.city")
public record CityProperties(@NotBlank String name) {}

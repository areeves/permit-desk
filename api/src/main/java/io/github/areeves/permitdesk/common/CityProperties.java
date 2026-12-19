package io.github.areeves.permitdesk.common;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * The fictional city. The default lives in application.yaml.
 *
 * @param timeZone where a calendar day ends for the city, as when a certificate "expires on" a day
 */
@Validated
@ConfigurationProperties("app.city")
public record CityProperties(
        @NotBlank String name, @NotNull @DefaultValue("UTC") ZoneId timeZone) {}

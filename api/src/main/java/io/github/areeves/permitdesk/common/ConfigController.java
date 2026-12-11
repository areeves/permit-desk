package io.github.areeves.permitdesk.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public settings the web app needs. Never put secrets here. */
@RestController
@RequestMapping("/api/v1/config")
class ConfigController {

    private final CityProperties city;

    ConfigController(CityProperties city) {
        this.city = city;
    }

    @GetMapping
    PublicConfig config() {
        return new PublicConfig(city.name());
    }

    record PublicConfig(String cityName) {}
}

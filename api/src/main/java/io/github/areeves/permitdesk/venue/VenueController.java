package io.github.areeves.permitdesk.venue;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/venues")
class VenueController {

    private final VenueService venues;

    VenueController(VenueService venues) {
        this.venues = venues;
    }

    @GetMapping
    List<VenueView> list() {
        return venues.all().stream()
                .map(venue -> new VenueView(venue.getId(), venue.getName(), venue.isPark()))
                .toList();
    }

    record VenueView(long id, String name, boolean park) {}
}

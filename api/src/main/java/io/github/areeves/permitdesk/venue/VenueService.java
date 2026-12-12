package io.github.areeves.permitdesk.venue;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VenueService {

    private final VenueRepository venues;

    VenueService(VenueRepository venues) {
        this.venues = venues;
    }

    @Transactional(readOnly = true)
    public List<Venue> all() {
        return venues.findAll(Sort.by("name"));
    }

    @Transactional(readOnly = true)
    public Optional<Venue> find(long id) {
        return venues.findById(id);
    }
}

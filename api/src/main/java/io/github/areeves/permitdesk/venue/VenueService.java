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

    /**
     * Holds a venue until the caller's transaction ends. Take it before checking who else holds the
     * venue, so two people cannot each act on a check that the other is about to change.
     */
    @Transactional
    public void lock(long id) {
        venues.findForUpdate(id);
    }
}

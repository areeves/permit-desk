package io.github.areeves.permitdesk.application;

import io.github.areeves.permitdesk.identity.User;
import io.github.areeves.permitdesk.venue.Venue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "application")
class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version private long version;

    private int revision = 1;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id")
    private Venue venue;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    private String eventName;

    @Enumerated(EnumType.STRING)
    private EventType eventType;

    private String organizerName;
    private String organizerEmail;
    private String organizerPhone;
    private Instant setupStart;
    private Instant eventStart;
    private Instant eventEnd;
    private Instant teardownEnd;
    private Integer expectedAttendance;
    private boolean roadClosure;
    private boolean alcohol;
    private boolean foodVendors;
    private boolean amplifiedSound;
    private boolean tents;
    private boolean openFlame;
    private Instant createdAt;
    private Instant updatedAt;

    protected Application() {}

    Application(User owner, Instant now) {
        this.owner = owner;
        this.status = ApplicationStatus.DRAFT;
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Replaces every editable detail with the form's values. Blank text becomes empty. */
    void apply(ApplicationForm form, Venue venue, Instant now) {
        this.venue = venue;
        this.eventName = clean(form.eventName());
        this.eventType = form.eventType();
        this.organizerName = clean(form.organizerName());
        this.organizerEmail = clean(form.organizerEmail());
        this.organizerPhone = clean(form.organizerPhone());
        this.setupStart = form.setupStart();
        this.eventStart = form.eventStart();
        this.eventEnd = form.eventEnd();
        this.teardownEnd = form.teardownEnd();
        this.expectedAttendance = form.expectedAttendance();
        this.roadClosure = Boolean.TRUE.equals(form.roadClosure());
        this.alcohol = Boolean.TRUE.equals(form.alcohol());
        this.foodVendors = Boolean.TRUE.equals(form.foodVendors());
        this.amplifiedSound = Boolean.TRUE.equals(form.amplifiedSound());
        this.tents = Boolean.TRUE.equals(form.tents());
        this.openFlame = Boolean.TRUE.equals(form.openFlame());
        this.updatedAt = now;
    }

    void moveTo(ApplicationStatus next, Instant now) {
        if (!ApplicationWorkflow.canMove(status, next)) {
            throw new IllegalStateException("Cannot move from " + status + " to " + next);
        }
        this.status = next;
        this.updatedAt = now;
    }

    /** Marks a change that leaves the status alone, such as one department approving. */
    void touch(Instant now) {
        this.updatedAt = now;
    }

    void startNewRevision() {
        this.revision++;
    }

    private static String clean(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.strip();
    }

    Long getId() {
        return id;
    }

    long getVersion() {
        return version;
    }

    int getRevision() {
        return revision;
    }

    User getOwner() {
        return owner;
    }

    Venue getVenue() {
        return venue;
    }

    ApplicationStatus getStatus() {
        return status;
    }

    String getEventName() {
        return eventName;
    }

    EventType getEventType() {
        return eventType;
    }

    String getOrganizerName() {
        return organizerName;
    }

    String getOrganizerEmail() {
        return organizerEmail;
    }

    String getOrganizerPhone() {
        return organizerPhone;
    }

    Instant getSetupStart() {
        return setupStart;
    }

    Instant getEventStart() {
        return eventStart;
    }

    Instant getEventEnd() {
        return eventEnd;
    }

    Instant getTeardownEnd() {
        return teardownEnd;
    }

    Integer getExpectedAttendance() {
        return expectedAttendance;
    }

    boolean isRoadClosure() {
        return roadClosure;
    }

    boolean isAlcohol() {
        return alcohol;
    }

    boolean isFoodVendors() {
        return foodVendors;
    }

    boolean isAmplifiedSound() {
        return amplifiedSound;
    }

    boolean isTents() {
        return tents;
    }

    boolean isOpenFlame() {
        return openFlame;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}

package io.github.areeves.permitdesk.application;

public enum AttachmentKind {
    INSURANCE_CERTIFICATE("Certificate of insurance"),
    SITE_PLAN("Site plan"),
    ROUTE_MAP("Route map");

    private final String label;

    AttachmentKind(String label) {
        this.label = label;
    }

    String label() {
        return label;
    }
}

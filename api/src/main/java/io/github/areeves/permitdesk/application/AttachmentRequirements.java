package io.github.areeves.permitdesk.application;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Which documents an application needs, decided by its saved details. */
final class AttachmentRequirements {

    private AttachmentRequirements() {}

    /** Each required kind with the reason the applicant is shown. */
    static Map<AttachmentKind, String> required(Application a) {
        Map<AttachmentKind, String> required = new LinkedHashMap<>();
        required.put(AttachmentKind.INSURANCE_CERTIFICATE, "Every event needs one.");
        if (a.isTents() || a.isFoodVendors()) {
            String what =
                    a.isTents() && a.isFoodVendors()
                            ? "tents and food vendors"
                            : a.isTents() ? "tents" : "food vendors";
            required.put(AttachmentKind.SITE_PLAN, "Needed because the event has " + what + ".");
        }
        if (a.isRoadClosure()) {
            required.put(AttachmentKind.ROUTE_MAP, "Needed because the event closes a road.");
        }
        return required;
    }

    /** Problems keyed {@code attachments.<KIND>} for each required kind not yet uploaded. */
    static Map<String, String> missing(Application a, Set<AttachmentKind> uploaded) {
        Map<String, String> problems = new LinkedHashMap<>();
        for (AttachmentKind kind : required(a).keySet()) {
            if (!uploaded.contains(kind)) {
                problems.put(
                        "attachments." + kind.name(),
                        "Upload the " + kind.label().toLowerCase(Locale.ROOT) + ".");
            }
        }
        return problems;
    }
}

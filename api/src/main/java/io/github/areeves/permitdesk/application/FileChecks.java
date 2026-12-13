package io.github.areeves.permitdesk.application;

import java.util.Arrays;
import java.util.Optional;

/** Checks on uploaded files that do not trust what the browser claims. */
final class FileChecks {

    static final int SNIFF_BYTES = 8;

    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'
    };
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    private FileChecks() {}

    /** The real type from the first bytes: PDF, PNG or JPEG, or empty for anything else. */
    static Optional<String> detectType(byte[] head) {
        if (startsWith(head, PDF)) {
            return Optional.of("application/pdf");
        }
        if (startsWith(head, PNG)) {
            return Optional.of("image/png");
        }
        if (startsWith(head, JPEG)) {
            return Optional.of("image/jpeg");
        }
        return Optional.empty();
    }

    /** A safe name to show and offer for download: no folders, no control characters. */
    static String displayName(String uploadedName) {
        String name = uploadedName == null ? "" : uploadedName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (name.isEmpty()) {
            return "upload";
        }
        return name.length() > 150 ? name.substring(name.length() - 150) : name;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        return data.length >= prefix.length
                && Arrays.equals(Arrays.copyOf(data, prefix.length), prefix);
    }
}

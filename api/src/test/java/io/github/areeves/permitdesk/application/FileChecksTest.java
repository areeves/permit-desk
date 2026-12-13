package io.github.areeves.permitdesk.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FileChecksTest {

    @Test
    void recognisesPdfPngAndJpegByTheirFirstBytes() {
        assertThat(FileChecks.detectType("%PDF-1.7".getBytes())).contains("application/pdf");
        assertThat(FileChecks.detectType(new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}))
                .contains("image/png");
        assertThat(FileChecks.detectType(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}))
                .contains("image/jpeg");
    }

    @Test
    void refusesEverythingElse() {
        assertThat(FileChecks.detectType("<html>".getBytes())).isEmpty();
        assertThat(FileChecks.detectType(new byte[0])).isEmpty();
        assertThat(FileChecks.detectType("%PD".getBytes())).isEmpty();
    }

    @Test
    void displayNamesLoseFoldersAndControlCharacters() {
        assertThat(FileChecks.displayName("C:\\Users\\pat\\plan.pdf")).isEqualTo("plan.pdf");
        assertThat(FileChecks.displayName("../../etc/passwd")).isEqualTo("passwd");
        assertThat(FileChecks.displayName("a\r\nb.pdf")).isEqualTo("ab.pdf");
        assertThat(FileChecks.displayName("   ")).isEqualTo("upload");
        assertThat(FileChecks.displayName(null)).isEqualTo("upload");
    }

    @Test
    void longNamesKeepTheirEnding() {
        String name = FileChecks.displayName("x".repeat(300) + ".pdf");

        assertThat(name).hasSize(150).endsWith(".pdf");
    }
}

package com.example.compatiblelab;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import static org.assertj.core.api.Assertions.*;

class PdfSummaryServiceTest {
    private final PdfSummaryService service = new PdfSummaryService();

    @Test void readsSampleTitleAndPageCount() throws Exception {
        PdfSummaryService.PdfSummary result = service.sample();
        assertThat(result.title()).isEqualTo("Upgrade compatibility sample");
        assertThat(result.pages()).isEqualTo(1);
    }

    @Test void readsAnotherDocumentRatherThanReturningHardcodedValues() throws Exception {
        try (InputStream input = new ClassPathResource("samples/two-pages.pdf").getInputStream()) {
            PdfSummaryService.PdfSummary result = service.inspect(input.readAllBytes());
            assertThat(result.title()).isEqualTo("Two page test document");
            assertThat(result.pages()).isEqualTo(2);
        }
    }

    @Test void rejectsNonPdfInput() {
        assertThatThrownBy(() -> service.inspect("This is not a PDF".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(IOException.class);
    }
}

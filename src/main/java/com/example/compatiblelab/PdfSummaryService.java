package com.example.compatiblelab;

import java.io.IOException;
import java.io.InputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
public class PdfSummaryService {
    public PdfSummary sample() throws IOException {
        try (InputStream input = new ClassPathResource("samples/sample.pdf").getInputStream()) {
            return inspect(input.readAllBytes());
        }
    }

    public PdfSummary inspect(byte[] bytes) throws IOException {
        // PDFBox 3.x removes this API; changing the version alone cannot compile.
        try (PDDocument document = PDDocument.load(bytes)) {
            return new PdfSummary(document.getDocumentInformation().getTitle(),
                    document.getNumberOfPages());
        }
    }

    public record PdfSummary(String title, int pages) { }
}

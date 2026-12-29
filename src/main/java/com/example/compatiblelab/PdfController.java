package com.example.compatiblelab;

import java.io.IOException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PdfController {
    private final PdfSummaryService service;

    public PdfController(PdfSummaryService service) { this.service = service; }

    @GetMapping("/api/pdf/summary")
    public PdfSummaryService.PdfSummary summary() throws IOException {
        return service.sample();
    }
}

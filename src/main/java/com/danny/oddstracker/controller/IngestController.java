package com.danny.oddstracker.controller;

import com.danny.oddstracker.service.OddsIngestionService;
import com.danny.oddstracker.service.IngestResult;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ingest")
public class IngestController {
    private final OddsIngestionService ingestionService;

    public IngestController(OddsIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping
    public IngestResult ingest(@RequestParam String sport) {
        return ingestionService.ingest(sport);
    }
}

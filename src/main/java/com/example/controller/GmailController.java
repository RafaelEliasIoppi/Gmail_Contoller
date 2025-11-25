package com.example.controller;

import org.springframework.web.bind.annotation.*;
import com.example.service.GmailService;
import com.example.service.GeminiClassifier;
import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/gmail")
public class GmailController {

    private final GmailService gmailService;

    public GmailController(GmailService gmailService) {
        this.gmailService = gmailService;
    }

    @GetMapping("/internships")
    public List<Map<String, String>> getInternshipEmails() throws IOException {
        List<Map<String, String>> emails = gmailService.listMessagesDetailed();
        List<Map<String, String>> internships = new ArrayList<>();

        for (Map<String, String> email : emails) {
            if (GeminiClassifier.isInternshipEmail(
                    email.getOrDefault("subject", ""),
                    email.getOrDefault("snippet", ""))) {
                internships.add(GeminiClassifier.extractInternshipDetails(
                    email.getOrDefault("subject", ""),
                    email.getOrDefault("snippet", "")));
            }
        }
        return internships;
    }
}

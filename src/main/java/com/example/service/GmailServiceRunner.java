package com.example.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class GmailServiceRunner implements CommandLineRunner {

    private final GmailService gmailService;

    public GmailServiceRunner(GmailService gmailService) {
        this.gmailService = gmailService;
    }

    @Override
    public void run(String... args) throws Exception {
        System.out.println("🔎 Iniciando processamento de e-mails de estágio em TI...");
        gmailService.processInternshipEmailsAndExport();
        System.out.println("✅ Planilha 'internships.xlsx' gerada com sucesso!");
    }
}

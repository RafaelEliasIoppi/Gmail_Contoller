package com.example.service;

import java.util.HashMap;
import java.util.Map;

/**
 * Classificador simples para identificar e extrair dados de emails sobre vagas de
 * estágio em TI. Esta implementação é heurística (palavras-chave) para permitir
 * compilação e execução sem dependências externas de IA.
 */
public class GeminiClassifier {

    // Palavras-chave típicas que sugerem vagas de estágio em TI
    private static final String[] KEYWORDS = new String[]{"estágio", "estagiário", "vaga", "oportunidade", "internship", "trainee", "júnior", "junior"};

    public static boolean isInternshipEmail(String subject, String snippet) {
        String combined = (subject == null ? "" : subject + " ") + (snippet == null ? "" : snippet);
        combined = combined.toLowerCase();

        for (String kw : KEYWORDS) {
            if (combined.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    public static Map<String, String> extractInternshipDetails(String subject, String snippet) {
        Map<String, String> result = new HashMap<>();
        result.put("company", "");
        result.put("contact", "");
        result.put("title", subject == null ? "" : subject);
        result.put("snippet", snippet == null ? "" : snippet);
        result.put("subject", subject == null ? "" : subject);

        // Heurística simples para tentar extrair nome da empresa e contato
        String lower = snippet == null ? "" : snippet.toLowerCase();
        if (lower.contains("empresa:") || lower.contains("company:")) {
            String[] parts = snippet.split("\n");
            for (String p : parts) {
                if (p.toLowerCase().contains("empresa:") || p.toLowerCase().contains("company:")) {
                    result.put("company", p.substring(p.indexOf(":" ) + 1).trim());
                }
                if (p.toLowerCase().contains("contato:") || p.toLowerCase().contains("contact:")) {
                    result.put("contact", p.substring(p.indexOf(":" ) + 1).trim());
                }
            }
        }

        return result;
    }
}

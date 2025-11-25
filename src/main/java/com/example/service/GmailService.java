package com.example.service;

import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePartHeader;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

@Service
public class GmailService {

    private static final Logger log = LoggerFactory.getLogger(GmailService.class);
    // O cliente Gmail pode não estar configurado em ambientes de desenvolvimento.
    @Autowired(required = false)
    private Gmail gmail;
    private static final String USER_ID = "me"; // Representa o usuário logado

    public GmailService() {
        // Construtor padrão para permitir inicialização mesmo sem bean Gmail
    }


    /**
     * Constrói e envia um email.
     * @param to Destinatário.
     * @param subject Assunto.
     * @param body Corpo do email.
     * @throws MessagingException, IOException
     */
    public void sendEmail(String to, String subject, String body) throws MessagingException, IOException {
        if (gmail == null) {
            throw new IllegalStateException("Gmail client not configured. Configure a bean of type com.google.api.services.gmail.Gmail to enable sending emails.");
        }
        MimeMessage email = createEmail(to, USER_ID, subject, body);
        sendMessage(gmail, USER_ID, email);
    }

    private MimeMessage createEmail(String to, String from, String subject, String body) throws MessagingException {
        MimeMessage email = new MimeMessage(Session.getDefaultInstance(System.getProperties()));
        email.setFrom(new InternetAddress(from));
        email.addRecipient(javax.mail.Message.RecipientType.TO, new InternetAddress(to));
        email.setSubject(subject);
        email.setText(body);
        return email;
    }

    private Message sendMessage(Gmail service, String userId, MimeMessage email) throws IOException, MessagingException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        email.writeTo(baos);
        String encodedEmail = Base64.getUrlEncoder().encodeToString(baos.toByteArray());
        Message message = new Message().setRaw(encodedEmail);
        
        // Envia a mensagem
        message = service.users().messages().send(userId, message).execute();
        return message;
    }

    /**
     * Lista mensagens da Inbox (detalhado).
     * @return Lista de mapas com detalhes da mensagem.
     * @throws IOException
     */
    public List<Map<String, String>> listMessagesDetailed() throws IOException {
        if (gmail == null) {
            log.warn("Gmail client not configured — retornando lista vazia.");
            return Collections.emptyList();
        }
        ListMessagesResponse response = gmail.users().messages().list(USER_ID).setLabelIds(Collections.singletonList("INBOX")).execute();
        List<Map<String, String>> detailedMessages = new ArrayList<>();
        
        List<Message> messages = response.getMessages();
        if (messages != null) {
            for (Message message : messages) {
                // Busca detalhes de cada mensagem
                Message fullMessage = gmail.users().messages().get(USER_ID, message.getId()).setFormat("metadata").setFields("id,snippet,payload/headers").execute();

                Map<String, String> details = new HashMap<>();
                details.put("id", fullMessage.getId());
                details.put("snippet", fullMessage.getSnippet());
                
                // Extrai Remetente e Assunto dos headers
                if (fullMessage.getPayload() != null && fullMessage.getPayload().getHeaders() != null) {
                    for (MessagePartHeader header : fullMessage.getPayload().getHeaders()) {
                        if ("Subject".equalsIgnoreCase(header.getName())) {
                            details.put("subject", header.getValue());
                        } else if ("From".equalsIgnoreCase(header.getName())) {
                            details.put("from", header.getValue());
                        }
                    }
                }
                detailedMessages.add(details);
            }
        }
        return detailedMessages;
    }

    /**
     * Obtém uma mensagem por ID, incluindo o corpo (raw content).
     * @param messageId ID da mensagem.
     * @return Mapa com detalhes e corpo da mensagem.
     * @throws IOException
     */
    public Map<String, Object> getMessageById(String messageId) throws IOException {
        if (gmail == null) {
            log.warn("Gmail client not configured — getMessageById retornará mapa vazio.");
            Map<String, Object> empty = new HashMap<>();
            empty.put("id", messageId);
            empty.put("snippet", "");
            empty.put("body", "");
            empty.put("attachments", Collections.emptyList());
            return empty;
        }
        Message message = gmail.users().messages().get(USER_ID, messageId).setFormat("full").execute();
        
        Map<String, Object> result = new HashMap<>();
        result.put("id", message.getId());
        result.put("snippet", message.getSnippet());

        // Extrai Headers
        if (message.getPayload() != null && message.getPayload().getHeaders() != null) {
            for (MessagePartHeader header : message.getPayload().getHeaders()) {
                if ("Subject".equalsIgnoreCase(header.getName())) {
                    result.put("subject", header.getValue());
                } else if ("From".equalsIgnoreCase(header.getName())) {
                    result.put("from", header.getValue());
                }
            }
        }
        
        // Simples decodificação do corpo (melhoria necessária para corpo complexo HTML/Texto)
        String body = extractBody(message);
        result.put("body", body);
        
        // Placeholder para anexos (implementação completa seria mais complexa)
        result.put("attachments", Collections.emptyList()); 
        
        return result;
    }

    // Função auxiliar para extrair o corpo de forma simplificada
    private String extractBody(Message message) {
        if (message.getPayload() != null && message.getPayload().getParts() != null) {
            for (com.google.api.services.gmail.model.MessagePart part : message.getPayload().getParts()) {
                if ("text/html".equals(part.getMimeType()) && part.getBody() != null && part.getBody().getData() != null) {
                    // Retorna a parte HTML decodificada
                    return new String(Base64.getUrlDecoder().decode(part.getBody().getData()));
                } else if ("text/plain".equals(part.getMimeType()) && part.getBody() != null && part.getBody().getData() != null) {
                    // Retorna a parte Text decodificada
                    return new String(Base64.getUrlDecoder().decode(part.getBody().getData()));
                }
            }
        }
        // Se for um corpo simples sem partes
        if (message.getPayload() != null && message.getPayload().getBody() != null && message.getPayload().getBody().getData() != null) {
             return new String(Base64.getUrlDecoder().decode(message.getPayload().getBody().getData()));
        }
        return null;
    }

    /**
     * ⚠️ O MÉTODO DELETAR PERMANENTEMENTE CORRIGIDO ⚠️
     * * Move uma mensagem para a lixeira e, em seguida, a apaga permanentemente.
     * Esta é a única forma de garantir a exclusão permanente via API.
     * * @param messageId O ID da mensagem a ser permanentemente excluída.
     * @throws IOException
     */
    public void trashMessageThenEmpty(String messageId) throws IOException {
        if (gmail == null) {
            log.warn("Gmail client not configured — trashMessageThenEmpty não fará nada para id={}", messageId);
            return;
        }
        // 1. Mover para a Lixeira (trash)
        // Isso é tecnicamente um 'modify' no Gmail para adicionar a label TRASH.
        // Tentamos mover para o lixo primeiro.
        try {
             gmail.users().messages().trash(USER_ID, messageId).execute();
        } catch (IOException e) {
            // Se já estiver no lixo ou não for encontrado (404), continuamos para o delete.
            if (!e.getMessage().contains("404")) {
                 throw e;
            }
        }
       
        // 2. Apagar permanentemente (delete)
        // Este comando remove o email de qualquer pasta, incluindo o lixo, permanentemente.
        // O escopo de acesso precisa ser 'gmail.modify' (ou superior) para esta operação.
        gmail.users().messages().delete(USER_ID, messageId).execute();
    }

    /**
 * Usa IA (Gemini) para identificar e-mails sobre vagas de estágio em TI
 * e salva os resultados em uma planilha.
 */
public void processInternshipEmailsAndExport() throws IOException {
    // 1. Listar mensagens da Inbox
    List<Map<String, String>> messages = listMessagesDetailed();

    // 2. Filtrar com Gemini (pseudo-código: chamada ao modelo de IA)
    List<Map<String, String>> internshipEmails = new ArrayList<>();
    for (Map<String, String> msg : messages) {
        String subject = msg.getOrDefault("subject", "");
        String snippet = msg.getOrDefault("snippet", "");

        // Aqui você chamaria o Gemini para classificar o conteúdo:
        boolean isInternship = GeminiClassifier.isInternshipEmail(subject, snippet);

        if (isInternship) {
            Map<String, String> extracted = GeminiClassifier.extractInternshipDetails(subject, snippet);
            internshipEmails.add(extracted);
        }
    }

    // 3. Exportar para planilha (exemplo usando Apache POI para Excel)
    exportToExcel(internshipEmails, "internships.xlsx");
}

/**
 * Exporta os dados para uma planilha Excel.
 */
private void exportToExcel(List<Map<String, String>> data, String fileName) throws IOException {
    Workbook workbook = new XSSFWorkbook();
    Sheet sheet = workbook.createSheet("Vagas Estágio TI");

    // Cabeçalho
    Row header = sheet.createRow(0);
    header.createCell(0).setCellValue("Empresa");
    header.createCell(1).setCellValue("Assunto");
    header.createCell(2).setCellValue("Contato");
    header.createCell(3).setCellValue("Resumo");

    // Dados
    int rowNum = 1;
    for (Map<String, String> entry : data) {
        Row row = sheet.createRow(rowNum++);
        row.createCell(0).setCellValue(entry.getOrDefault("company", ""));
        row.createCell(1).setCellValue(entry.getOrDefault("subject", ""));
        row.createCell(2).setCellValue(entry.getOrDefault("contact", ""));
        row.createCell(3).setCellValue(entry.getOrDefault("snippet", ""));
    }

    // Salvar arquivo
    try (FileOutputStream fos = new FileOutputStream(fileName)) {
        workbook.write(fos);
    }
    workbook.close();
}

}
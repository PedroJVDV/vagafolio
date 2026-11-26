package com.vagafolio.ingestion.service;

import com.vagafolio.events.dto.JobIngestedEvent;
import com.vagafolio.events.enums.JobLevel;
import com.vagafolio.events.enums.JobSourceType;
import com.vagafolio.events.enums.WorkMode;
import com.vagafolio.ingestion.config.EncryptionService;
import com.vagafolio.ingestion.domain.entity.EmailSourceEntity;
import com.vagafolio.ingestion.repository.EmailSourceRepository;
import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.InternetAddress;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Leitor de e-mails via Jakarta Mail IMAP (suporte a senha de app e XOAUTH2).
 * Sanitiza HTML com Jsoup Safelist.none() e nunca loga credenciais.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImapEmailReaderService {

    private static final int MAX_MESSAGES_PER_RUN = 50;

    private static final List<String> JOB_KEYWORDS = List.of(
            "vaga", "oportunidade", "processo seletivo", "estágio", "estagio",
            "júnior", "junior", "desenvolvedor", "developer", "software engineer",
            "carreira", "recrutamento", "talent", "entrevista"
    );

    private static final Pattern HTTPS_URL_PATTERN = Pattern.compile("https://[^\\s\"'<>\\)]+");

    private final EmailSourceRepository emailSourceRepository;
    private final EncryptionService encryptionService;
    private final JobPriorityFilterService priorityFilterService;

    public List<JobIngestedEvent> fetchAllActiveEmailSources() {
        List<EmailSourceEntity> sources = emailSourceRepository.findByActiveTrue();
        List<JobIngestedEvent> collected = new ArrayList<>();

        for (EmailSourceEntity source : sources) {
            try {
                collected.addAll(readFromSource(source));
            } catch (Exception e) {
                log.warn("Falha ao ler e-mails da fonte id={}, host={}: {}",
                        source.getId(), source.getImapHost(), e.getMessage());
            }
        }
        return collected;
    }

    public List<JobIngestedEvent> readFromSource(EmailSourceEntity source) {
        if (source == null || !source.isActive()) {
            return List.of();
        }

        String credential = encryptionService.decrypt(source.getEncryptedCredential());
        if (credential == null || credential.isBlank()) {
            return List.of();
        }

        Properties props = buildImapProperties(source);
        Session session = Session.getInstance(props);
        List<JobIngestedEvent> events = new ArrayList<>();

        try (Store store = session.getStore("imaps")) {
            store.connect(source.getImapHost(), source.getImapPort(), source.getEmailAddress(), credential);

            try (Folder inbox = store.getFolder("INBOX")) {
                inbox.open(Folder.READ_ONLY);
                int total = inbox.getMessageCount();
                if (total == 0) {
                    return List.of();
                }

                int start = Math.max(1, total - MAX_MESSAGES_PER_RUN + 1);
                Message[] messages = inbox.getMessages(start, total);

                for (Message message : messages) {
                    JobIngestedEvent event = parseMessage(message, source);
                    if (event != null) {
                        events.add(event);
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Erro na leitura IMAP para " + source.getImapHost(), e);
        }

        return events;
    }

    private Properties buildImapProperties(EmailSourceEntity source) {
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", source.getImapHost());
        props.put("mail.imaps.port", String.valueOf(source.getImapPort()));
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imaps.connectiontimeout", "10000");
        props.put("mail.imaps.timeout", "15000");

        if ("XOAUTH2".equalsIgnoreCase(source.getAuthType())) {
            props.put("mail.imaps.auth.mechanisms", "XOAUTH2");
            props.put("mail.imaps.sasl.enable", "true");
        }
        return props;
    }

    private JobIngestedEvent parseMessage(Message message, EmailSourceEntity source) throws Exception {
        String subject = sanitizeText(message.getSubject());
        RawContent rawContent = extractContent(message);
        String cleanBody = sanitizeHtmlToPlainText(rawContent.htmlOrText());

        if (!isJobRelated(subject, cleanBody)) {
            return null;
        }

        String applyUrl = extractFirstHttpsUrl(rawContent.htmlOrText());
        String company = extractCompanyFromSender(message.getFrom());
        String location = extractLocationHint(subject + " " + cleanBody);

        WorkMode workMode = priorityFilterService.classifyWorkMode(null, subject, cleanBody, location);
        JobLevel level = priorityFilterService.classifyJobLevel(subject, cleanBody);
        boolean spCapital = priorityFilterService.isSpCapital(location);

        Date sentDate = message.getSentDate();
        Instant publishedAt = sentDate != null ? sentDate.toInstant() : Instant.now();

        String externalId = buildExternalId(source, message, subject);

        return JobIngestedEvent.builder()
                .externalId(externalId)
                .title(subject.isBlank() ? "Oportunidade via E-mail" : subject)
                .company(company)
                .location(location)
                .isSpCapital(spCapital)
                .workMode(workMode)
                .level(level)
                .sourceType(JobSourceType.EMAIL)
                .sourceName(source.getEmailAddress())
                .applyUrl(applyUrl)
                .description(truncate(cleanBody, 4000))
                .publishedAt(publishedAt)
                .targetUserId(source.getUserId())
                .build();
    }

    private boolean isJobRelated(String subject, String body) {
        String combined = (subject + " " + body).toLowerCase(Locale.ROOT);
        for (String keyword : JOB_KEYWORDS) {
            if (combined.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private RawContent extractContent(Message message) throws Exception {
        Object content = message.getContent();
        if (content instanceof String text) {
            return new RawContent(text);
        }
        if (content instanceof Multipart multipart) {
            StringBuilder htmlBuilder = new StringBuilder();
            StringBuilder textBuilder = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart part = multipart.getBodyPart(i);
                if (part.isMimeType("text/html")) {
                    htmlBuilder.append(part.getContent()).append("\n");
                } else if (part.isMimeType("text/plain")) {
                    textBuilder.append(part.getContent()).append("\n");
                } else if (part.getContent() instanceof Multipart nested) {
                    textBuilder.append(extractFromMultipart(nested)).append("\n");
                }
            }
            String result = !htmlBuilder.isEmpty() ? htmlBuilder.toString() : textBuilder.toString();
            return new RawContent(result);
        }
        return new RawContent("");
    }

    private String extractFromMultipart(Multipart multipart) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            if (part.isMimeType("text/plain") || part.isMimeType("text/html")) {
                sb.append(part.getContent()).append("\n");
            }
        }
        return sb.toString();
    }

    private String sanitizeHtmlToPlainText(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String cleaned = Jsoup.clean(raw, Safelist.none());
        return Jsoup.parse(cleaned).text().replaceAll("\\s+", " ").trim();
    }

    private String sanitizeText(String raw) {
        if (raw == null) {
            return "";
        }
        return Jsoup.clean(raw, Safelist.none()).replaceAll("\\s+", " ").trim();
    }

    private String extractFirstHttpsUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Matcher matcher = HTTPS_URL_PATTERN.matcher(raw);
        return matcher.find() ? matcher.group() : null;
    }

    private String extractCompanyFromSender(Address[] fromAddresses) {
        if (fromAddresses == null || fromAddresses.length == 0) {
            return "Remetente não identificado";
        }
        if (fromAddresses[0] instanceof InternetAddress inet) {
            if (inet.getPersonal() != null && !inet.getPersonal().isBlank()) {
                return sanitizeText(inet.getPersonal());
            }
            String addr = inet.getAddress();
            if (addr != null && addr.contains("@")) {
                return addr.substring(addr.indexOf('@') + 1);
            }
        }
        return sanitizeText(fromAddresses[0].toString());
    }

    private String extractLocationHint(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("são paulo") || lower.contains("sao paulo")) {
            return "São Paulo, SP";
        }
        if (lower.contains("remoto") || lower.contains("remote") || lower.contains("home office")) {
            return "Remoto";
        }
        return "";
    }

    private String buildExternalId(EmailSourceEntity source, Message message, String subject) throws Exception {
        String[] messageIdHeaders = message.getHeader("Message-ID");
        if (messageIdHeaders != null && messageIdHeaders.length > 0 && !messageIdHeaders[0].isBlank()) {
            return messageIdHeaders[0].trim();
        }
        String raw = source.getId() + "|" + subject + "|" + message.getMessageNumber();
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest).substring(0, 24);
    }

    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
    }

    private record RawContent(String htmlOrText) {
    }
}

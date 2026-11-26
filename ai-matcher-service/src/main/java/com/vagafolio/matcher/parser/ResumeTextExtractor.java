package com.vagafolio.matcher.parser;

import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Component
public class ResumeTextExtractor {

    private static final Map<String, Pattern> SKILL_PATTERNS = buildSkillPatterns();

    public String extractText(String fileName, String contentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }

        String lowerName = fileName != null ? fileName.toLowerCase(Locale.ROOT) : "";
        String lowerType = contentType != null ? contentType.toLowerCase(Locale.ROOT) : "";

        try {
            String rawText;
            if (lowerName.endsWith(".pdf") || lowerType.contains("pdf")) {
                rawText = extractFromPdf(bytes);
            } else if (lowerName.endsWith(".docx") || lowerType.contains("wordprocessingml")) {
                rawText = extractFromDocx(bytes);
            } else {
                rawText = new String(bytes, StandardCharsets.UTF_8);
            }
            return normalizeWhitespace(rawText);
        } catch (Exception ex) {
            log.warn("Falha ao extrair texto do arquivo '{}' (contentType={}): {}", fileName, contentType, ex.getMessage());
            return "";
        }
    }

    public List<String> extractSkills(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> detected = new ArrayList<>();
        for (Map.Entry<String, Pattern> entry : SKILL_PATTERNS.entrySet()) {
            if (entry.getValue().matcher(text).find()) {
                detected.add(entry.getKey());
            }
        }
        return detected;
    }

    private String extractFromPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String extractFromDocx(byte[] bytes) throws IOException {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
             XWPFDocument document = new XWPFDocument(bais);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private String normalizeWhitespace(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replaceAll("[ \\t\\x0B\\f]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private static Map<String, Pattern> buildSkillPatterns() {
        Map<String, Pattern> map = new LinkedHashMap<>();
        register(map, "Java", "\\bjava\\b");
        register(map, "Spring", "\\bspring(\\s+boot|\\s+mvc|\\s+data|\\s+security)?\\b");
        register(map, "Angular", "\\bangular\\b");
        register(map, "TypeScript", "\\btypescript\\b");
        register(map, "JavaScript", "\\bjavascript\\b");
        register(map, "React", "\\breact(\\.js|js)?\\b");
        register(map, "Node.js", "\\bnode(\\.js|js)?\\b");
        register(map, "Python", "\\bpython\\b");
        register(map, "SQL", "\\bsql\\b");
        register(map, "PostgreSQL", "\\bpostgres(ql)?\\b");
        register(map, "MySQL", "\\bmysql\\b");
        register(map, "Docker", "\\bdocker\\b");
        register(map, "Kubernetes", "\\bkubernetes\\b|\\bk8s\\b");
        register(map, "RabbitMQ", "\\brabbitmq\\b");
        register(map, "Kafka", "\\bkafka\\b");
        register(map, "Git", "\\bgit\\b");
        register(map, "REST", "\\brest(ful)?\\b");
        register(map, "HTML", "\\bhtml5?\\b");
        register(map, "CSS", "\\bcss3?\\b");
        register(map, "AWS", "\\baws\\b");
        register(map, "Linux", "\\blinux\\b");
        register(map, "C#", "(?<![\\w])c#(?![\\w])");
        register(map, ".NET", "(?<![\\w])\\.net(?![\\w])");
        register(map, "Go", "\\bgolang\\b");
        register(map, "JUnit", "\\bjunit\\b");
        register(map, "Maven", "\\bmaven\\b");
        return map;
    }

    private static void register(Map<String, Pattern> map, String label, String regex) {
        map.put(label, Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE));
    }
}

package com.vagafolio.matcher.parser;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ResumeTextExtractorTest {

    private final ResumeTextExtractor extractor = new ResumeTextExtractor();

    @Test
    void shouldExtractTextAndSkillsFromTxt() {
        String content = "Desenvolvedor Java Jr com Spring Boot, PostgreSQL, Docker, RabbitMQ e Git.";
        String text = extractor.extractText("curriculo.txt", "text/plain", content.getBytes(StandardCharsets.UTF_8));
        List<String> skills = extractor.extractSkills(text);

        assertThat(text).contains("Desenvolvedor Java Jr");
        assertThat(skills).contains("Java", "Spring", "PostgreSQL", "Docker", "RabbitMQ", "Git");
    }

    @Test
    void shouldExtractTextFromDocx() throws Exception {
        byte[] docxBytes;
        try (XWPFDocument doc = new XWPFDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            XWPFParagraph p = doc.createParagraph();
            p.createRun().setText("Experiencia com Angular, TypeScript e SQL.");
            doc.write(baos);
            docxBytes = baos.toByteArray();
        }

        String text = extractor.extractText("cv.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", docxBytes);
        List<String> skills = extractor.extractSkills(text);

        assertThat(text).contains("Angular");
        assertThat(skills).contains("Angular", "TypeScript", "SQL");
    }

    @Test
    void shouldExtractTextFromPdf() throws Exception {
        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Estagio Python React Docker");
                cs.endText();
            }
            doc.save(baos);
            pdfBytes = baos.toByteArray();
        }

        String text = extractor.extractText("cv.pdf", "application/pdf", pdfBytes);
        List<String> skills = extractor.extractSkills(text);

        assertThat(text).contains("Estagio Python React Docker");
        assertThat(skills).contains("Python", "React", "Docker");
    }
}

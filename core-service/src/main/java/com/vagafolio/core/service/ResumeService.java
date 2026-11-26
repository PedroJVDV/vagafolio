package com.vagafolio.core.service;

import com.vagafolio.core.domain.entity.ResumeEntity;
import com.vagafolio.core.dto.resume.ResumeResponse;
import com.vagafolio.core.exception.BadRequestException;
import com.vagafolio.core.exception.ResourceNotFoundException;
import com.vagafolio.core.repository.ResumeRepository;
import com.vagafolio.events.RabbitMQConstants;
import com.vagafolio.events.dto.ResumeUploadedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ResumeService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final int MAX_TXT_PREVIEW_CHARS = 4000;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt");

    private final ResumeRepository resumeRepository;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public ResumeResponse upload(UUID userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Arquivo de currículo é obrigatório");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Arquivo excede o limite máximo de 5MB");
        }

        String originalName = file.getOriginalFilename();
        String safeFileName = sanitizeFileName(originalName);
        String extension = extractExtension(safeFileName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Formato não suportado. Envie apenas arquivos PDF, DOCX ou TXT");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Não foi possível ler o arquivo enviado");
        }

        validateMagicBytes(extension, bytes);

        String resolvedContentType = resolveContentType(extension);
        String extractedPreview = extractPreviewIfTxt(extension, bytes);

        ResumeEntity resume = resumeRepository.findByUserId(userId)
                .orElseGet(() -> ResumeEntity.builder().userId(userId).build());

        resume.setFileName(safeFileName);
        resume.setContentType(resolvedContentType);
        if (extractedPreview != null) {
            resume.setExtractedText(extractedPreview);
        } else {
            resume.setExtractedText(null);
        }
        resume.setUploadedAt(Instant.now());

        ResumeEntity saved = resumeRepository.save(resume);

        ResumeUploadedEvent event = ResumeUploadedEvent.builder()
                .resumeId(saved.getId())
                .userId(userId)
                .fileName(saved.getFileName())
                .contentType(saved.getContentType())
                .fileBytesBase64(Base64.getEncoder().encodeToString(bytes))
                .uploadedAt(saved.getUploadedAt())
                .build();

        rabbitTemplate.convertAndSend(
                RabbitMQConstants.EXCHANGE_EVENTS,
                RabbitMQConstants.ROUTING_KEY_RESUME_UPLOADED,
                event
        );

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ResumeResponse getMyResume(UUID userId) {
        ResumeEntity resume = resumeRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Currículo ainda não enviado"));
        return toResponse(resume);
    }

    private String sanitizeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "curriculo";
        }
        String baseName = Paths.get(originalName).getFileName().toString();
        return baseName.replaceAll("[\\r\\n\\\\/]+", "_");
    }

    private String extractExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    private void validateMagicBytes(String extension, byte[] bytes) {
        switch (extension) {
            case "pdf" -> {
                if (bytes.length < 5
                        || bytes[0] != 0x25
                        || bytes[1] != 0x50
                        || bytes[2] != 0x44
                        || bytes[3] != 0x46
                        || bytes[4] != 0x2D) {
                    throw new BadRequestException("Arquivo PDF inválido (assinatura não corresponde)");
                }
            }
            case "docx" -> {
                if (bytes.length < 4
                        || bytes[0] != 0x50
                        || bytes[1] != 0x4B
                        || bytes[2] != 0x03
                        || bytes[3] != 0x04) {
                    throw new BadRequestException("Arquivo DOCX inválido (assinatura não corresponde)");
                }
            }
            case "txt" -> {
                for (byte b : bytes) {
                    if (b == 0x00) {
                        throw new BadRequestException("Arquivo TXT inválido (conteúdo binário detectado)");
                    }
                }
                try {
                    StandardCharsets.UTF_8.newDecoder()
                            .onMalformedInput(CodingErrorAction.REPORT)
                            .onUnmappableCharacter(CodingErrorAction.REPORT)
                            .decode(ByteBuffer.wrap(bytes));
                } catch (CharacterCodingException ex) {
                    throw new BadRequestException("Arquivo TXT inválido (codificação UTF-8 inválida)");
                }
            }
            default -> throw new BadRequestException("Extensão de arquivo não permitida");
        }
    }

    private String resolveContentType(String extension) {
        return switch (extension) {
            case "pdf" -> "application/pdf";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "txt" -> "text/plain";
            default -> "application/octet-stream";
        };
    }

    private String extractPreviewIfTxt(String extension, byte[] bytes) {
        if (!"txt".equals(extension)) {
            return null;
        }
        String text = new String(bytes, StandardCharsets.UTF_8).trim();
        if (text.length() > MAX_TXT_PREVIEW_CHARS) {
            return text.substring(0, MAX_TXT_PREVIEW_CHARS);
        }
        return text;
    }

    private ResumeResponse toResponse(ResumeEntity entity) {
        return ResumeResponse.builder()
                .id(entity.getId())
                .fileName(entity.getFileName())
                .contentType(entity.getContentType())
                .extractedText(entity.getExtractedText())
                .skillsSummary(entity.getSkillsSummary())
                .uploadedAt(entity.getUploadedAt())
                .build();
    }
}

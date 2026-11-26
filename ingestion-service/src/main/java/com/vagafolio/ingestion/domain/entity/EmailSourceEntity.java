package com.vagafolio.ingestion.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Configuração IMAP/OAuth2 de conta de e-mail por usuário para ingestão de vagas.
 */
@Entity
@Table(name = "email_sources", schema = "ingestion")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailSourceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "imap_host", nullable = false)
    private String imapHost;

    @Column(name = "imap_port", nullable = false)
    private int imapPort;

    @Column(name = "email_address", nullable = false)
    private String emailAddress;

    @Column(name = "encrypted_credential", nullable = false, columnDefinition = "TEXT")
    private String encryptedCredential;

    @Column(name = "auth_type", nullable = false, length = 32)
    private String authType;

    @Column(nullable = false)
    private boolean active;
}

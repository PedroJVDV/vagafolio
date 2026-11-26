package com.vagafolio.core.dto.email;

import com.vagafolio.core.domain.enums.EmailAuthType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailConfigResponse {
    private UUID id;
    private String imapHost;
    private Integer imapPort;
    private String emailAddress;
    private EmailAuthType authType;
    private boolean active;
    private boolean credentialConfigured;
    private Instant updatedAt;
}

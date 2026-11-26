package com.vagafolio.core.dto.email;

import com.vagafolio.core.domain.enums.EmailAuthType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmailConfigRequest {

    @NotBlank(message = "Host IMAP é obrigatório")
    @Size(max = 255)
    private String imapHost;

    @NotNull(message = "Porta IMAP é obrigatória")
    @Min(value = 1, message = "Porta IMAP inválida")
    @Max(value = 65535, message = "Porta IMAP inválida")
    private Integer imapPort;

    @NotBlank(message = "E-mail é obrigatório")
    @Email(message = "E-mail inválido")
    @Size(max = 255)
    private String emailAddress;

    @NotBlank(message = "Credencial é obrigatória")
    @Size(max = 1024)
    private String credential;

    @NotNull(message = "Tipo de autenticação é obrigatório")
    private EmailAuthType authType;

    private boolean active = true;
}

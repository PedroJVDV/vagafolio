package com.vagafolio.core.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class GoogleSignInRequest {

    @NotBlank(message = "Credencial Google obrigatória")
    @Size(max = 8192, message = "Credencial Google inválida")
    private String credential;
}

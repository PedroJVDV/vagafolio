package com.vagafolio.core.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiConnectionTestResponse {
    private boolean reachable;
    private Integer statusCode;
    private Integer jobsFound;
    private String message;
    private Instant testedAt;
}

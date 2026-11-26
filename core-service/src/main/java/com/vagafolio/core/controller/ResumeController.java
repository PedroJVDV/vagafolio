package com.vagafolio.core.controller;

import com.vagafolio.core.config.UserPrincipal;
import com.vagafolio.core.dto.resume.ResumeResponse;
import com.vagafolio.core.service.ResumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/resumes")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeResponse> upload(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file) {
        ResumeResponse response = resumeService.upload(principal.getId(), file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<ResumeResponse> getMyResume(@AuthenticationPrincipal UserPrincipal principal) {
        ResumeResponse response = resumeService.getMyResume(principal.getId());
        return ResponseEntity.ok(response);
    }
}

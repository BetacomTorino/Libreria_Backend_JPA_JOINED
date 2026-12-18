package com.betacom.be.controllers;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.betacom.be.services.interfaces.IUploadServices;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
public class UploadController {

    private final IUploadServices imageService;

    @GetMapping("/covers/{filename}")
    public ResponseEntity<Resource> getCover(
            @PathVariable String filename) {

        Resource image = imageService.getCover("covers/" + filename);

        MediaType contentType = filename.toLowerCase().endsWith(".png")
                ? MediaType.IMAGE_PNG
                : MediaType.IMAGE_JPEG;

        return ResponseEntity.ok()
                .contentType(contentType)
                .cacheControl(
                    CacheControl.maxAge(
                        java.time.Duration.ofDays(30)
                    ).cachePublic()
                )
                .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    "inline; filename=\"" + filename + "\""
                )
                .body(image);
    }
}

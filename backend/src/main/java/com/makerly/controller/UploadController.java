package com.makerly.controller;

import com.makerly.dto.upload.CloudinarySignRequest;
import com.makerly.dto.upload.CloudinarySignResponse;
import com.makerly.service.CloudinaryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private final CloudinaryService cloudinaryService;

    public UploadController(CloudinaryService cloudinaryService) {
        this.cloudinaryService = cloudinaryService;
    }

    @PostMapping("/sign")
    @PreAuthorize("hasAnyRole('SELLER', 'ADMIN')")
    public ResponseEntity<CloudinarySignResponse> signUpload(@Valid @RequestBody CloudinarySignRequest request) {
        return ResponseEntity.ok(cloudinaryService.createSignedUpload(request));
    }
}

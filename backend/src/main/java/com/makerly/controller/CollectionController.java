package com.makerly.controller;

import com.makerly.dto.collection.CollectionDto;
import com.makerly.service.CollectionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/collections")
public class CollectionController {

    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @GetMapping("/active")
    public ResponseEntity<List<CollectionDto>> active() {
        return ResponseEntity.ok(collectionService.listActiveCollections());
    }

    @GetMapping("/{slug}")
    public ResponseEntity<CollectionDto> bySlug(@PathVariable String slug) {
        return ResponseEntity.ok(collectionService.getBySlug(slug));
    }
}

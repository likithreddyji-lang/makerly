package com.makerly.service;

import com.makerly.dto.collection.CollectionDto;
import com.makerly.dto.collection.CollectionRequest;
import com.makerly.entity.CollectionProduct;
import com.makerly.entity.FestivalCollection;
import com.makerly.entity.Product;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ConflictException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.FestivalCollectionRepository;
import com.makerly.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class CollectionService {

    private final FestivalCollectionRepository collectionRepo;
    private final ProductRepository productRepo;
    private final AuditLogService auditLogService;

    public CollectionService(FestivalCollectionRepository collectionRepo,
                             ProductRepository productRepo,
                             AuditLogService auditLogService) {
        this.collectionRepo = collectionRepo;
        this.productRepo = productRepo;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<CollectionDto> listActiveCollections() {
        return collectionRepo.findActiveAt(Instant.now()).stream()
                .map(c -> CollectionDto.from(c, true))
                .toList();
    }

    @Transactional(readOnly = true)
    public CollectionDto getBySlug(String slug) {
        FestivalCollection c = collectionRepo.findBySlug(slug)
                .filter(col -> col.isActive()
                        && !col.getStartDate().isAfter(Instant.now())
                        && !col.getEndDate().isBefore(Instant.now()))
                .orElseThrow(() -> new ResourceNotFoundException("Collection not found."));
        return CollectionDto.from(c, true);
    }

    @Transactional(readOnly = true)
    public List<CollectionDto> listAllForAdmin() {
        return collectionRepo.findAll().stream()
                .map(c -> CollectionDto.from(c, false))
                .toList();
    }

    @Transactional
    public CollectionDto create(Long adminUserId, CollectionRequest req) {
        if (!req.endDate().isAfter(req.startDate())) {
            throw new BadRequestException("End date must be after start date.");
        }
        String slug = toSlug(req.name());
        if (collectionRepo.existsBySlug(slug)) {
            throw new ConflictException("A collection with this name already exists.");
        }

        FestivalCollection collection = new FestivalCollection();
        collection.setSlug(slug);
        applyFields(collection, req);
        collection = collectionRepo.save(collection);

        auditLogService.log(adminUserId, "COLLECTION_CREATED", "COLLECTION", collection.getId(),
                "Created collection: " + collection.getName());
        return CollectionDto.from(collection, false);
    }

    @Transactional
    public CollectionDto update(Long adminUserId, Long collectionId, CollectionRequest req) {
        if (!req.endDate().isAfter(req.startDate())) {
            throw new BadRequestException("End date must be after start date.");
        }
        FestivalCollection collection = collectionRepo.findById(collectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Collection not found."));
        applyFields(collection, req);
        collection = collectionRepo.save(collection);

        auditLogService.log(adminUserId, "COLLECTION_UPDATED", "COLLECTION", collection.getId(),
                "Updated collection: " + collection.getName());
        return CollectionDto.from(collection, false);
    }

    private void applyFields(FestivalCollection c, CollectionRequest req) {
        c.setName(req.name().trim());
        c.setDescription(req.description() != null ? req.description().trim() : null);
        c.setBannerImageUrl(req.bannerImageUrl() != null ? req.bannerImageUrl().trim() : null);
        c.setStartDate(req.startDate());
        c.setEndDate(req.endDate());
        c.setActive(req.active());

        c.getCollectionProducts().clear();
        if (req.productIds() != null) {
            int order = 0;
            for (Long pid : req.productIds().stream().distinct().toList()) {
                Product p = productRepo.findById(pid)
                        .orElseThrow(() -> new ResourceNotFoundException("Product #" + pid + " not found."));
                CollectionProduct cp = new CollectionProduct();
                cp.setCollection(c);
                cp.setProduct(p);
                cp.setSortOrder(order++);
                c.getCollectionProducts().add(cp);
            }
        }
    }

    private static String toSlug(String name) {
        return name.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}

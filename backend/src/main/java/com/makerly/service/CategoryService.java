package com.makerly.service;

import com.makerly.dto.category.CategoryDto;
import com.makerly.dto.category.CreateCategoryRequest;
import com.makerly.dto.category.UpdateReturnDefaultRequest;
import com.makerly.entity.Category;
import com.makerly.entity.ReturnPolicyDefault;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ConflictException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.CategoryRepository;
import com.makerly.repository.ReturnPolicyDefaultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepo;
    private final ReturnPolicyDefaultRepository returnDefaultRepo;
    private final AuditLogService auditLogService;

    public CategoryService(CategoryRepository categoryRepo,
                           ReturnPolicyDefaultRepository returnDefaultRepo,
                           AuditLogService auditLogService) {
        this.categoryRepo = categoryRepo;
        this.returnDefaultRepo = returnDefaultRepo;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listActiveCategories() {
        return categoryRepo.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> CategoryDto.from(c, c.getReturnPolicyDefault()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> listAllForAdmin() {
        return categoryRepo.findAll().stream()
                .map(c -> CategoryDto.from(c, c.getReturnPolicyDefault()))
                .toList();
    }

    @Transactional
    public CategoryDto createCategory(Long adminUserId, CreateCategoryRequest req) {
        validateReturnDefault(req.defaultReturnable(), req.defaultDays(), req.maxDays());
        String slug = toSlug(req.name());
        if (categoryRepo.existsByNameIgnoreCaseOrSlug(req.name().trim(), slug)) {
            throw new ConflictException("Category with this name already exists.");
        }

        Category category = new Category();
        category.setName(req.name().trim());
        category.setSlug(slug);
        category.setDescription(req.description() != null ? req.description().trim() : null);
        category.setActive(true);
        category = categoryRepo.save(category);

        ReturnPolicyDefault rpd = new ReturnPolicyDefault();
        rpd.setCategory(category);
        rpd.setDefaultReturnable(req.defaultReturnable());
        rpd.setDefaultDays(req.defaultReturnable() ? req.defaultDays() : 0);
        rpd.setMaxDays(req.defaultReturnable() ? req.maxDays() : 0);
        rpd = returnDefaultRepo.save(rpd);
        category.setReturnPolicyDefault(rpd);

        auditLogService.log(adminUserId, "CATEGORY_CREATED", "CATEGORY", category.getId(),
                "Created category: " + category.getName());
        return CategoryDto.from(category, rpd);
    }

    @Transactional
    public CategoryDto updateReturnDefaults(Long adminUserId, Long categoryId, UpdateReturnDefaultRequest req) {
        validateReturnDefault(req.defaultReturnable(), req.defaultDays(), req.maxDays());
        Category category = categoryRepo.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        ReturnPolicyDefault rpd = returnDefaultRepo.findByCategoryId(categoryId).orElseGet(() -> {
            ReturnPolicyDefault created = new ReturnPolicyDefault();
            created.setCategory(category);
            return created;
        });
        rpd.setDefaultReturnable(req.defaultReturnable());
        rpd.setDefaultDays(req.defaultReturnable() ? req.defaultDays() : 0);
        rpd.setMaxDays(req.maxDays());
        rpd = returnDefaultRepo.save(rpd);

        auditLogService.log(adminUserId, "RETURN_DEFAULTS_UPDATED", "CATEGORY", categoryId,
                "returnable=" + req.defaultReturnable() + ", defaultDays=" + rpd.getDefaultDays() + ", maxDays=" + rpd.getMaxDays());
        return CategoryDto.from(category, rpd);
    }

    private void validateReturnDefault(boolean returnable, int defaultDays, int maxDays) {
        if (!returnable && defaultDays != 0) {
            throw new BadRequestException("Default return days must be 0 when category is not returnable by default.");
        }
        if (returnable && (defaultDays < 1 || maxDays < defaultDays)) {
            throw new BadRequestException("When returnable, defaultDays must be >= 1 and maxDays >= defaultDays.");
        }
        if (maxDays < defaultDays) {
            throw new BadRequestException("maxDays cannot be less than defaultDays.");
        }
    }

    private static String toSlug(String name) {
        return name.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }
}

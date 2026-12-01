package com.makerly.service;

import com.makerly.dto.product.ProductDto;
import com.makerly.dto.product.ProductMediaRequest;
import com.makerly.dto.product.ProductRequest;
import com.makerly.entity.*;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ForbiddenException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.CategoryRepository;
import com.makerly.repository.ProductRepository;
import com.makerly.repository.ReturnPolicyDefaultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductService {

    public static final int MAX_IMAGES_PER_PRODUCT = 5;

    private final ProductRepository productRepo;
    private final CategoryRepository categoryRepo;
    private final ReturnPolicyDefaultRepository returnDefaultRepo;
    private final SellerService sellerService;
    private final AuditLogService auditLogService;

    public ProductService(ProductRepository productRepo,
                          CategoryRepository categoryRepo,
                          ReturnPolicyDefaultRepository returnDefaultRepo,
                          SellerService sellerService,
                          AuditLogService auditLogService) {
        this.productRepo = productRepo;
        this.categoryRepo = categoryRepo;
        this.returnDefaultRepo = returnDefaultRepo;
        this.sellerService = sellerService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ProductDto createProduct(Long userId, ProductRequest req) {
        SellerProfile seller = sellerService.getApprovedSellerForUser(userId);
        Category category = categoryRepo.findById(req.categoryId())
                .filter(Category::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        Product product = new Product();
        product.setSeller(seller);
        product.setStatus(ProductStatus.PENDING_REVIEW);
        applyProductFields(product, category, req);
        return ProductDto.from(productRepo.save(product));
    }

    @Transactional
    public ProductDto updateProduct(Long userId, Long productId, ProductRequest req) {
        SellerProfile seller = sellerService.getApprovedSellerForUser(userId);
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));

        if (!product.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("You can only edit your own products.");
        }
        if (product.getStatus() == ProductStatus.REMOVED) {
            throw new BadRequestException("Removed products cannot be edited.");
        }

        Category category = categoryRepo.findById(req.categoryId())
                .filter(Category::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found."));

        applyProductFields(product, category, req);
        return ProductDto.from(productRepo.save(product));
    }

    @Transactional(readOnly = true)
    public List<ProductDto> listSellerProducts(Long userId) {
        SellerProfile seller = sellerService.getApprovedSellerForUser(userId);
        return productRepo.findBySellerIdOrderByCreatedAtDesc(seller.getId()).stream()
                .map(ProductDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDto getProductById(Long productId, Long viewerUserId, boolean isAdmin) {
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (product.getStatus() != ProductStatus.LIVE) {
            boolean isOwner = viewerUserId != null && product.getSeller().getUser().getId().equals(viewerUserId);
            if (!isAdmin && !isOwner) {
                throw new ResourceNotFoundException("Product not found.");
            }
        }
        return ProductDto.from(product);
    }

    @Transactional(readOnly = true)
    public List<ProductDto> listForAdmin(ProductStatus status) {
        List<Product> list = status != null
                ? productRepo.findByStatusOrderByCreatedAtDesc(status)
                : productRepo.findAllByOrderByCreatedAtDesc();
        return list.stream().map(ProductDto::from).toList();
    }

    @Transactional
    public ProductDto approveProduct(Long productId, Long adminUserId) {
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (product.getSeller().getStatus() != SellerStatus.APPROVED) {
            throw new BadRequestException("Cannot approve product from an unapproved seller.");
        }
        product.setStatus(ProductStatus.LIVE);
        product.setRemovalReason(null);
        product = productRepo.save(product);

        auditLogService.log(adminUserId, "PRODUCT_APPROVED", "PRODUCT", productId,
                "Approved product: " + product.getTitle());
        return ProductDto.from(product);
    }

    @Transactional
    public ProductDto removeProduct(Long productId, Long adminUserId, String reason) {
        Product product = productRepo.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        product.setStatus(ProductStatus.REMOVED);
        product.setRemovalReason(reason.trim());
        product = productRepo.save(product);

        auditLogService.log(adminUserId, "PRODUCT_REMOVED", "PRODUCT", productId,
                "Removed product: " + reason.trim());
        return ProductDto.from(product);
    }

    private void applyProductFields(Product product, Category category, ProductRequest req) {
        ReturnPolicyDefault rpd = returnDefaultRepo.findByCategoryId(category.getId())
                .orElseGet(() -> {
                    ReturnPolicyDefault fallback = new ReturnPolicyDefault();
                    fallback.setDefaultReturnable(true);
                    fallback.setDefaultDays(7);
                    fallback.setMaxDays(14);
                    return fallback;
                });

        boolean returnable = req.returnable() != null ? req.returnable() : rpd.isDefaultReturnable();
        int windowDays = req.returnWindowDays() != null
                ? req.returnWindowDays()
                : (returnable ? rpd.getDefaultDays() : 0);

        validateReturnRules(rpd, returnable, windowDays);

        product.setCategory(category);
        product.setTitle(req.title().trim());
        product.setDescription(req.description().trim());
        product.setPricePaise(req.pricePaise());
        product.setStock(req.stock());
        product.setReturnable(returnable);
        product.setReturnWindowDays(windowDays);
        product.setReturnConditions(req.returnConditions() != null ? req.returnConditions().trim() : null);

        if (req.media() != null) {
            if (req.media().size() > MAX_IMAGES_PER_PRODUCT) {
                throw new BadRequestException("A maximum of 5 images are allowed per product.");
            }
            product.getMedia().clear();
            int idx = 0;
            for (ProductMediaRequest mr : req.media()) {
                if (mr.type() != MediaType.IMAGE) {
                    throw new BadRequestException("Version 1 supports IMAGE uploads only; VIDEO is not enabled yet.");
                }
                ProductMedia media = new ProductMedia();
                media.setProduct(product);
                media.setType(MediaType.IMAGE);
                media.setUrl(mr.url().trim());
                media.setPublicId(mr.publicId() != null ? mr.publicId().trim() : null);
                media.setSortOrder(mr.sortOrder() > 0 ? mr.sortOrder() : idx);
                product.getMedia().add(media);
                idx++;
            }
        }
    }

    private void validateReturnRules(ReturnPolicyDefault rpd, boolean returnable, int windowDays) {
        if (!rpd.isDefaultReturnable() && rpd.getMaxDays() == 0 && returnable) {
            throw new BadRequestException("Products in this category cannot be marked returnable.");
        }
        if (returnable) {
            if (windowDays < 1 || windowDays > rpd.getMaxDays()) {
                throw new BadRequestException(
                        "Return window days must be between 1 and " + rpd.getMaxDays() + " for this category.");
            }
        } else if (windowDays != 0) {
            throw new BadRequestException("Return window days must be 0 when product is not returnable.");
        }
    }
}

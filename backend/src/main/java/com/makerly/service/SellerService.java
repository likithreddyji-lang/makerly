package com.makerly.service;

import com.makerly.dto.seller.*;
import com.makerly.entity.*;
import com.makerly.event.SellerStatusChangedEvent;
import com.makerly.exception.ConflictException;
import com.makerly.exception.ForbiddenException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.MakerStoryRepository;
import com.makerly.repository.SellerProfileRepository;
import com.makerly.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class SellerService {

    private final SellerProfileRepository sellerRepo;
    private final MakerStoryRepository storyRepo;
    private final UserRepository userRepo;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;

    public SellerService(SellerProfileRepository sellerRepo,
                         MakerStoryRepository storyRepo,
                         UserRepository userRepo,
                         AuditLogService auditLogService,
                         ApplicationEventPublisher eventPublisher) {
        this.sellerRepo = sellerRepo;
        this.storyRepo = storyRepo;
        this.userRepo = userRepo;
        this.auditLogService = auditLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public SellerProfileDto apply(Long userId, SellerApplicationRequest req) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        SellerProfile profile = sellerRepo.findByUserId(userId).orElse(null);
        if (profile != null && profile.getStatus() == SellerStatus.APPROVED) {
            throw new ConflictException("Your seller profile is already approved.");
        }
        if (profile != null && profile.getStatus() == SellerStatus.PENDING) {
            throw new ConflictException("Your seller application is already pending review.");
        }

        if (profile == null) {
            profile = new SellerProfile();
            profile.setUser(user);
        }
        profile.setBusinessName(req.businessName().trim());
        profile.setCity(req.city().trim());
        profile.setState(req.state().trim());
        profile.setCraftType(req.craftType().trim());
        profile.setBio(req.bio() != null ? req.bio().trim() : null);
        profile.setDeclarationAccepted(true);
        profile.setDeclarationAcceptedAt(Instant.now());
        profile.setStatus(SellerStatus.PENDING);
        profile.setVerified(false);
        profile.setRejectionReason(null);

        return SellerProfileDto.from(sellerRepo.save(profile));
    }

    @Transactional(readOnly = true)
    public SellerProfileDto getMyProfile(Long userId) {
        SellerProfile profile = sellerRepo.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller application not found."));
        return SellerProfileDto.from(profile);
    }

    @Transactional(readOnly = true)
    public SellerProfile getApprovedSellerForUser(Long userId) {
        SellerProfile profile = sellerRepo.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Only approved sellers can perform this action."));
        if (profile.getStatus() != SellerStatus.APPROVED) {
            throw new ForbiddenException("Your seller account is not approved yet.");
        }
        return profile;
    }

    @Transactional(readOnly = true)
    public SellerProfileDto getPublicSeller(Long sellerId) {
        SellerProfile profile = sellerRepo.findById(sellerId)
                .filter(s -> s.getStatus() == SellerStatus.APPROVED)
                .orElseThrow(() -> new ResourceNotFoundException("Seller not found."));
        return SellerProfileDto.from(profile);
    }

    @Transactional
    public MakerStoryDto upsertMyStory(Long userId, MakerStoryRequest req) {
        SellerProfile seller = getApprovedSellerForUser(userId);
        MakerStory story = storyRepo.findBySellerId(seller.getId()).orElseGet(() -> {
            MakerStory ms = new MakerStory();
            ms.setSeller(seller);
            return ms;
        });
        story.setPhotoUrl(req.photoUrl() != null && !req.photoUrl().isBlank() ? req.photoUrl().trim() : null);
        story.setPlace(req.place().trim());
        story.setStory(req.story().trim());
        story.setHowMade(req.howMade().trim());
        story = storyRepo.save(story);
        return MakerStoryDto.from(seller, story);
    }

    @Transactional(readOnly = true)
    public MakerStoryDto getPublicStory(Long sellerId) {
        SellerProfile seller = sellerRepo.findById(sellerId)
                .filter(s -> s.getStatus() == SellerStatus.APPROVED)
                .orElseThrow(() -> new ResourceNotFoundException("Seller not found."));
        MakerStory story = storyRepo.findBySellerId(sellerId).orElse(null);
        return MakerStoryDto.from(seller, story);
    }

    @Transactional(readOnly = true)
    public List<SellerProfileDto> listForAdmin(SellerStatus status) {
        List<SellerProfile> list = status != null
                ? sellerRepo.findByStatusOrderByCreatedAtAsc(status)
                : sellerRepo.findAllByOrderByCreatedAtDesc();
        return list.stream().map(SellerProfileDto::from).toList();
    }

    @Transactional
    public SellerProfileDto approve(Long sellerId, Long adminUserId) {
        SellerProfile seller = sellerRepo.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found."));
        seller.setStatus(SellerStatus.APPROVED);
        seller.setVerified(true);
        seller.setRejectionReason(null);
        seller.setReviewedBy(adminUserId);
        seller.setReviewedAt(Instant.now());
        seller = sellerRepo.save(seller);

        User user = seller.getUser();
        if (user.getRole() == Role.BUYER) {
            user.setRole(Role.SELLER);
            userRepo.save(user);
        }

        auditLogService.log(adminUserId, "SELLER_APPROVED", "SELLER_PROFILE", sellerId,
                "Approved seller: " + seller.getBusinessName());
        eventPublisher.publishEvent(new SellerStatusChangedEvent(
                user.getId(), seller.getId(), seller.getBusinessName(), SellerStatus.APPROVED, null));

        return SellerProfileDto.from(seller);
    }

    @Transactional
    public SellerProfileDto reject(Long sellerId, Long adminUserId, String reason) {
        SellerProfile seller = sellerRepo.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found."));
        seller.setStatus(SellerStatus.REJECTED);
        seller.setVerified(false);
        seller.setRejectionReason(reason.trim());
        seller.setReviewedBy(adminUserId);
        seller.setReviewedAt(Instant.now());
        seller = sellerRepo.save(seller);

        auditLogService.log(adminUserId, "SELLER_REJECTED", "SELLER_PROFILE", sellerId,
                "Rejected seller: " + reason.trim());
        eventPublisher.publishEvent(new SellerStatusChangedEvent(
                seller.getUser().getId(), seller.getId(), seller.getBusinessName(), SellerStatus.REJECTED, reason.trim()));

        return SellerProfileDto.from(seller);
    }
}

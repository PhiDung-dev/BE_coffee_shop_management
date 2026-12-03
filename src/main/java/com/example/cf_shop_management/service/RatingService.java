package com.example.cf_shop_management.service;

import com.example.cf_shop_management.dto.request.RatingCreateRequest;
import com.example.cf_shop_management.dto.request.RatingUpdateRequest;
import com.example.cf_shop_management.dto.response.ProductRatingSummaryResponse;
import com.example.cf_shop_management.dto.response.RatingResponse;
import com.example.cf_shop_management.entity.Account;
import com.example.cf_shop_management.entity.Order;
import com.example.cf_shop_management.entity.OrderItem;
import com.example.cf_shop_management.entity.Rating;
import com.example.cf_shop_management.exception.AppException;
import com.example.cf_shop_management.exception.ErrorCode;
import com.example.cf_shop_management.mapper.RatingMapper;
import com.example.cf_shop_management.repository.AccountRepository;
import com.example.cf_shop_management.repository.OrderItemRepository;
import com.example.cf_shop_management.repository.ProductRepository;
import com.example.cf_shop_management.repository.RatingRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RatingService {

    RatingRepository ratingRepository;
    OrderItemRepository orderItemRepository;
    AccountRepository accountRepository;
    ProductRepository productRepository;
    RatingMapper ratingMapper;

    @Transactional
    public RatingResponse createRating(RatingCreateRequest request) {
        OrderItem orderItem = orderItemRepository.findById(request.getOrderItemId())
                .orElseThrow(() -> new AppException(ErrorCode.ORDER_ITEM_NOT_FOUND));

        Account account = accountRepository.findById(request.getAccountId())
                .orElseThrow(() -> new AppException(ErrorCode.ACCOUNT_NOT_FOUND));

        Order order = orderItem.getOrder();

        // 1. Đảm bảo món này thuộc đơn hàng của chính tài khoản đang đánh giá
        if (order == null
                || order.getCustomerAccount() == null
                || !order.getCustomerAccount().getId().equals(account.getId())) {
            throw new AppException(ErrorCode.RATING_NOT_ALLOWED);
        }

        // 2. Chỉ cho phép đánh giá sau khi đơn hàng đã hoàn tất (COMPLETED)
        if (!"COMPLETED".equalsIgnoreCase(order.getStatus())) {
            throw new AppException(ErrorCode.RATING_NOT_ALLOWED);
        }

        // 3. Mỗi món trong một đơn chỉ được đánh giá đúng 1 lần
        if (ratingRepository.existsByOrderItemId(orderItem.getId())) {
            throw new AppException(ErrorCode.RATING_ALREADY_EXISTED);
        }

        Rating rating = ratingMapper.toRating(request);
        rating.setOrderItem(orderItem);
        rating.setAccount(account);
        if (request.getComment() != null) {
            rating.setComment(request.getComment().trim());
        }

        return ratingMapper.toRatingResponse(ratingRepository.save(rating));
    }

    @Transactional
    public RatingResponse updateRating(Long id, RatingUpdateRequest request) {
        Rating rating = ratingRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.RATING_NOT_FOUND));

        if (request.getComment() != null) {
            request.setComment(request.getComment().trim());
        }

        ratingMapper.updateRating(request, rating);

        return ratingMapper.toRatingResponse(ratingRepository.save(rating));
    }

    @Transactional(readOnly = true)
    public RatingResponse getRatingById(Long id) {
        Rating rating = ratingRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.RATING_NOT_FOUND));
        return ratingMapper.toRatingResponse(rating);
    }

    @Transactional(readOnly = true)
    public RatingResponse getRatingByOrderItemId(Long orderItemId) {
        Rating rating = ratingRepository.findByOrderItemId(orderItemId)
                .orElseThrow(() -> new AppException(ErrorCode.RATING_NOT_FOUND));
        return ratingMapper.toRatingResponse(rating);
    }

    @Transactional(readOnly = true)
    public Page<RatingResponse> getRatingsByProductId(Long productId, Pageable pageable) {
        if (!productRepository.existsById(productId)) {
            throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return ratingRepository.findByProductId(productId, pageable)
                .map(ratingMapper::toRatingResponse);
    }

    @Transactional(readOnly = true)
    public Page<RatingResponse> getRatingsByAccountId(Long accountId, Pageable pageable) {
        if (!accountRepository.existsById(accountId)) {
            throw new AppException(ErrorCode.ACCOUNT_NOT_FOUND);
        }
        return ratingRepository.findByAccountId(accountId, pageable)
                .map(ratingMapper::toRatingResponse);
    }

    @Transactional(readOnly = true)
    public ProductRatingSummaryResponse getProductRatingSummary(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new AppException(ErrorCode.PRODUCT_NOT_FOUND);
        }

        Double rawAvg = ratingRepository.getAverageScoreByProductId(productId);
        double roundedAvg = Math.round((rawAvg != null ? rawAvg : 0.0) * 10.0) / 10.0;
        long total = ratingRepository.countByProductId(productId);

        return ProductRatingSummaryResponse.builder()
                .productId(productId)
                .averageScore(roundedAvg)
                .totalRatings(total)
                .build();
    }

    @Transactional
    public void deleteRating(Long id) {
        if (!ratingRepository.existsById(id)) {
            throw new AppException(ErrorCode.RATING_NOT_FOUND);
        }
        ratingRepository.deleteById(id);
    }
}
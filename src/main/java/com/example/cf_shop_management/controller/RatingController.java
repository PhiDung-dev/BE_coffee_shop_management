package com.example.cf_shop_management.controller;

import com.example.cf_shop_management.dto.ApiResponse;
import com.example.cf_shop_management.dto.request.RatingCreateRequest;
import com.example.cf_shop_management.dto.request.RatingUpdateRequest;
import com.example.cf_shop_management.dto.response.ProductRatingSummaryResponse;
import com.example.cf_shop_management.dto.response.RatingResponse;
import com.example.cf_shop_management.service.RatingService;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ratings")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RatingController {

    RatingService ratingService;

    @PostMapping
    public ApiResponse<RatingResponse> createRating(@Valid @RequestBody RatingCreateRequest request) {
        return ApiResponse.<RatingResponse>builder()
                .result(ratingService.createRating(request))
                .build();
    }

    @PutMapping("/{id}")
    public ApiResponse<RatingResponse> updateRating(
            @PathVariable Long id,
            @Valid @RequestBody RatingUpdateRequest request
    ) {
        return ApiResponse.<RatingResponse>builder()
                .result(ratingService.updateRating(id, request))
                .build();
    }

    @GetMapping("/{id}")
    public ApiResponse<RatingResponse> getRatingById(@PathVariable Long id) {
        return ApiResponse.<RatingResponse>builder()
                .result(ratingService.getRatingById(id))
                .build();
    }

    @GetMapping("/order-item/{orderItemId}")
    public ApiResponse<RatingResponse> getRatingByOrderItemId(@PathVariable Long orderItemId) {
        return ApiResponse.<RatingResponse>builder()
                .result(ratingService.getRatingByOrderItemId(orderItemId))
                .build();
    }

    @GetMapping("/product/{productId}")
    public ApiResponse<Page<RatingResponse>> getRatingsByProductId(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        return ApiResponse.<Page<RatingResponse>>builder()
                .result(ratingService.getRatingsByProductId(productId, pageable))
                .build();
    }

    @GetMapping("/product/{productId}/summary")
    public ApiResponse<ProductRatingSummaryResponse> getProductRatingSummary(@PathVariable Long productId) {
        return ApiResponse.<ProductRatingSummaryResponse>builder()
                .result(ratingService.getProductRatingSummary(productId))
                .build();
    }

    @GetMapping("/account/{accountId}")
    public ApiResponse<Page<RatingResponse>> getRatingsByAccountId(
            @PathVariable Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ApiResponse.<Page<RatingResponse>>builder()
                .result(ratingService.getRatingsByAccountId(accountId, pageable))
                .build();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> deleteRating(@PathVariable Long id) {
        ratingService.deleteRating(id);
        return ApiResponse.<String>builder()
                .result("Xóa đánh giá thành công")
                .build();
    }
}
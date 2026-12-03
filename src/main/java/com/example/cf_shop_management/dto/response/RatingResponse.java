package com.example.cf_shop_management.dto.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RatingResponse {
    Long id;
    Long orderItemId;
    Long orderId;
    Long productId;
    String productName;
    Long accountId;
    String accountEmail;
    Integer score;
    String comment;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
}
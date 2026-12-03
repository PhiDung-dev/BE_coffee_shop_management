package com.example.cf_shop_management.mapper;

import com.example.cf_shop_management.dto.request.RatingCreateRequest;
import com.example.cf_shop_management.dto.request.RatingUpdateRequest;
import com.example.cf_shop_management.dto.response.RatingResponse;
import com.example.cf_shop_management.entity.Rating;
import org.mapstruct.*;

@Mapper(
        componentModel = "spring",
        nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE
)
public interface RatingMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderItem", ignore = true)
    @Mapping(target = "account", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Rating toRating(RatingCreateRequest request);

    @Mapping(target = "orderItemId", source = "orderItem.id")
    @Mapping(target = "orderId", source = "orderItem.order.id")
    @Mapping(target = "productId", source = "orderItem.product.id")
    @Mapping(target = "productName", source = "orderItem.product.name")
    @Mapping(target = "accountId", source = "account.id")
    @Mapping(target = "accountEmail", source = "account.email")
    RatingResponse toRatingResponse(Rating rating);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "orderItem", ignore = true)
    @Mapping(target = "account", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateRating(RatingUpdateRequest request, @MappingTarget Rating rating);
}
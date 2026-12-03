package com.example.cf_shop_management.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RatingCreateRequest {

    @NotNull(message = "orderItemId không được để trống")
    Long orderItemId;

    @NotNull(message = "accountId không được để trống")
    Long accountId;

    @NotNull(message = "Số sao đánh giá không được để trống")
    @Min(value = 1, message = "Số sao tối thiểu là 1")
    @Max(value = 5, message = "Số sao tối đa là 5")
    Integer score;

    @Size(max = 1000, message = "Nội dung đánh giá tối đa 1000 ký tự")
    String comment;
}
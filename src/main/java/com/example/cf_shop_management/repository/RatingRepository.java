package com.example.cf_shop_management.repository;

import com.example.cf_shop_management.entity.Rating;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RatingRepository extends JpaRepository<Rating, Long> {

    boolean existsByOrderItemId(Long orderItemId);

    Optional<Rating> findByOrderItemId(Long orderItemId);

    Page<Rating> findByAccountId(Long accountId, Pageable pageable);

    @Query("SELECT r FROM Rating r WHERE r.orderItem.product.id = :productId")
    Page<Rating> findByProductId(@Param("productId") Long productId, Pageable pageable);

    @Query("SELECT COUNT(r) FROM Rating r WHERE r.orderItem.product.id = :productId")
    long countByProductId(@Param("productId") Long productId);

    @Query("SELECT COALESCE(AVG(r.score), 0.0) FROM Rating r WHERE r.orderItem.product.id = :productId")
    Double getAverageScoreByProductId(@Param("productId") Long productId);
}
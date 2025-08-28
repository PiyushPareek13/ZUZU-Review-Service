package com.zuzu.reviews.infra.repo;

import com.zuzu.reviews.domain.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReviewRepo extends JpaRepository<Review, UUID> {
    Optional<Review> findByChecksum(String checksum);
}

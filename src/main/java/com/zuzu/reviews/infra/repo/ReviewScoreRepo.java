package com.zuzu.reviews.infra.repo;

import com.zuzu.reviews.domain.model.ReviewScore;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewScoreRepo extends JpaRepository<ReviewScore, Long> {
}

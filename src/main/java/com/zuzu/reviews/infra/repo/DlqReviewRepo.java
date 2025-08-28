package com.zuzu.reviews.infra.repo;

import com.zuzu.reviews.domain.model.DlqReview;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DlqReviewRepo extends JpaRepository<DlqReview, Long> {
}

package com.zuzu.reviews.infra.repo;

import com.zuzu.reviews.domain.model.FileIngested;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileIngestedRepo extends JpaRepository<FileIngested, String> {
}

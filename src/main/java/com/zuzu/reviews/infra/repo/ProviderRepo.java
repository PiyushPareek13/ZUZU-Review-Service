package com.zuzu.reviews.infra.repo;

import com.zuzu.reviews.domain.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProviderRepo extends JpaRepository<Provider, Integer> {
    Optional<Provider> findByName(String name);
}


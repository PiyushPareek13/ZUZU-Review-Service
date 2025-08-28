package com.zuzu.reviews.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "review_scores")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReviewScore {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "review_id")
    private Review review;

    private String dimension;
    private Double score;
}
package com.zuzu.reviews.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "dlq_reviews")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DlqReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fileKey;
    private Integer lineNo;
    @Column(columnDefinition = "text")
    private String error;
    @Column(columnDefinition = "text")
    private String payloadJson;
    private OffsetDateTime createdAt = OffsetDateTime.now();
}

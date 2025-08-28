package com.zuzu.reviews.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "reviews", indexes = {@Index(name = "idx_reviews_hotel_date", columnList = "hotel_id,reviewDateUtc")}, uniqueConstraints = @UniqueConstraint(columnNames = {"checksum"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Review {
    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "hotel_id")
    private Hotel hotel;

    @ManyToOne(optional = false)
    @JoinColumn(name = "provider_id")
    private Provider provider;

    private String providerReviewId;

    @Column(nullable = false)
    private OffsetDateTime reviewDateUtc;

    private Double ratingRaw;
    private Short ratingNorm0To100;

    private String title;
    @Column(columnDefinition = "text")
    private String comment;
    private String language;

    @Column(length = 44)
    private String checksum;
}
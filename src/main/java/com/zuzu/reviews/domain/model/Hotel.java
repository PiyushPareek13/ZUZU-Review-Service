package com.zuzu.reviews.domain.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "hotels", uniqueConstraints = @UniqueConstraint(columnNames = {"provider_id", "providerHotelId"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hotel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String providerHotelId; // from provider

    @ManyToOne(optional = false)
    @JoinColumn(name = "provider_id")
    private Provider provider;

    @Column(nullable = false)
    private String name;

    private String city;
    private String countryCode; // ISO-2
}
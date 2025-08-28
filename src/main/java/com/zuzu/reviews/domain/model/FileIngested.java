package com.zuzu.reviews.domain.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "files_ingested")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileIngested {
    @Id
    private String fileKey;
    private String etag;
    private Long sizeBytes;
    private OffsetDateTime processedAt;
    @Column(length = 16)
    private String status; // SUCCESS / FAILED / PARTIAL
    @Column(columnDefinition = "text")
    private String error;
    @Column(length = 44)
    private String checksum;
}
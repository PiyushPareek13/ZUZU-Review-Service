package com.zuzu.reviews.infra.s3;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class S3Service {
    private final S3Client s3;
    @Value("${app.s3.bucket}")
    private String bucket;
    @Value("${app.s3.prefixTemplate}")
    private String prefixTemplate;

    private static final DateTimeFormatter YYYY = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter MM = DateTimeFormatter.ofPattern("MM");
    private static final DateTimeFormatter DD = DateTimeFormatter.ofPattern("dd");

    public String prefixFor(String provider, LocalDate date) {
        return prefixTemplate.replace("${provider}", provider).replace("${yyyy}", date.format(YYYY)).replace("${MM}", date.format(MM)).replace("${dd}", date.format(DD));
    }

    public List<S3Object> list(String prefix) {
        List<S3Object> out = new ArrayList<>();
        String token = null;
        do {
            ListObjectsV2Request req = ListObjectsV2Request.builder().bucket(bucket).prefix(prefix).continuationToken(token).build();
            ListObjectsV2Response resp = s3.listObjectsV2(req);
            out.addAll(resp.contents());
            token = resp.nextContinuationToken();
        } while (token != null);
        return out;
    }

    public ResponseInputStream<GetObjectResponse> get(String key) {
        return s3.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
    }
}
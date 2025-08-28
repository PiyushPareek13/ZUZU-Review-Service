package com.zuzu.reviews.usecase;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zuzu.reviews.domain.model.*;
import com.zuzu.reviews.infra.repo.*;
import com.zuzu.reviews.infra.s3.S3Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class IngestFilesUseCase {
    private final S3Service s3;
    private final ProviderRepo providerRepo;
    private final HotelRepo hotelRepo;
    private final ReviewRepo reviewRepo;
    private final ReviewScoreRepo reviewScoreRepo;
    private final FileIngestedRepo fileIngestedRepo;
    private final DlqReviewRepo dlqRepo;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.ingestion.batchSize:500}")
    private int batchSize;
    @Value("${app.ingestion.maxFileWorkers:4}")
    private int maxFileWorkers;
    @Value("${app.ingestion.providers}")
    private List<String> providers;

    public void ingestRangeForAllProviders(LocalDate from, LocalDate to) {
        for (String p : providers) ingestRange(p, from, to);
    }

    public void ingestRange(String providerName, LocalDate from, LocalDate to) {
        Provider provider = providerRepo.findByName(providerName).orElseGet(() -> providerRepo.save(Provider.builder().name(providerName).build()));

        ExecutorService pool = Executors.newFixedThreadPool(maxFileWorkers);
        List<Future<?>> futures = new ArrayList<>();

        LocalDate d = from;
        while (!d.isAfter(to)) {
            String prefix = s3.prefixFor(providerName, d);
            for (S3Object obj : s3.list(prefix)) {
                String key = obj.key();
                Optional<FileIngested> existing = fileIngestedRepo.findById(key);
                if (existing.isPresent() && "SUCCESS".equals(existing.get().getStatus())) {
                    log.info("Skip already processed: {}", key);
                    continue;
                }
                futures.add(pool.submit(() -> processFile(provider, obj)));
            }
            d = d.plusDays(1);
        }

        pool.shutdown();
        try {
            pool.awaitTermination(7, TimeUnit.DAYS);
        } catch (InterruptedException ignored) {
        }
    }

    private void processFile(Provider provider, S3Object obj) {
        String key = obj.key();
        FileIngested rec = fileIngestedRepo.findById(key).orElse(FileIngested.builder().fileKey(key).etag(obj.eTag()).sizeBytes(obj.size()).build());

        int valid = 0;
        int invalid = 0;
        try (var in = s3.get(key); var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            List<Review> batch = new ArrayList<>(batchSize);
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                try {
                    RawReview raw = mapper.readValue(line, RawReview.class);
                    validate(raw);
                    Review review = transform(raw, provider);
                    batch.add(review);
                    if (batch.size() >= batchSize) {
                        upsertBatch(batch);
                        batch.clear();
                    }
                    valid++;
                } catch (Exception ex) {
                    invalid++;
                    dlqRepo.save(DlqReview.builder().fileKey(key).lineNo(lineNo).error(ex.getMessage()).payloadJson(line).build());
                    log.warn("Bad line {} in {}: {}", lineNo, key, ex.getMessage());
                }
            }
            if (!batch.isEmpty()) upsertBatch(batch);
            rec.setStatus("SUCCESS");
            rec.setProcessedAt(OffsetDateTime.now());
            fileIngestedRepo.save(rec);
            log.info("Processed {} (valid={}, invalid={})", key, valid, invalid);
        } catch (Exception e) {
            rec.setStatus("FAILED");
            rec.setError(e.getMessage());
            rec.setProcessedAt(OffsetDateTime.now());
            fileIngestedRepo.save(rec);
            log.error("Failed {}: {}", key, e.toString());
        }
    }

    private void upsertBatch(List<Review> batch) {
        for (Review r : batch) {
            reviewRepo.findByChecksum(r.getChecksum()).ifPresentOrElse(existing -> {
                // already ingested — optional update of mutable fields
            }, () -> reviewRepo.save(r));
        }
    }

    private void validate(RawReview raw) {
        if (raw.hotelId == null || raw.platform == null || raw.hotelName == null)
            throw new IllegalArgumentException("missing required fields");
        if (raw.comment == null || raw.comment.reviewDate == null)
            throw new IllegalArgumentException("missing comment/reviewDate");
    }

    private Review transform(RawReview raw, Provider provider) throws Exception {
        Hotel hotel = hotelRepo.findByProviderIdAndProviderHotelId(provider.getId(), String.valueOf(raw.hotelId)).orElseGet(() -> hotelRepo.save(Hotel.builder().provider(provider).providerHotelId(String.valueOf(raw.hotelId)).name(raw.hotelName).countryCode(opt(raw.comment, c -> c.reviewerInfo != null ? c.reviewerInfo.flagName : null).orElse(null)).build()));

        OffsetDateTime dt = OffsetDateTime.parse(raw.comment.reviewDate);
        double ratingRaw = opt(raw.comment, c -> c.rating).orElse(0.0);
        short norm = (short) Math.round(Math.min(100, Math.max(0, (ratingRaw / 10.0) * 100.0)));

        String checksum = checksum(linearize(raw));

        return Review.builder().hotel(hotel).provider(provider).providerReviewId(opt(raw.comment, c -> String.valueOf(c.hotelReviewId)).orElse(null)).reviewDateUtc(dt.withOffsetSameInstant(ZoneOffset.UTC)).ratingRaw(ratingRaw).ratingNorm0To100(norm).title(opt(raw.comment, c -> c.reviewTitle).orElse(null)).comment(opt(raw.comment, c -> c.reviewComments).orElse(null)).language(opt(raw.comment, c -> c.translateSource).orElse("en")).checksum(checksum).build();
    }

    private static <T, R> Optional<R> opt(T t, java.util.function.Function<T, R> fn) {
        return Optional.ofNullable(t).map(fn);
    }

    private static String checksum(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] dig = md.digest(s.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(dig);
    }

    private static String linearize(RawReview r) throws Exception {
        // stable subset to ensure idempotency (provider + hotel + reviewId + date + rating)
        String rid = r.comment != null ? String.valueOf(r.comment.hotelReviewId) : "";
        String date = r.comment != null ? r.comment.reviewDate : "";
        return r.platform + "|" + r.hotelId + "|" + rid + "|" + date + "|" + (r.comment != null ? r.comment.rating : 0.0);
    }

    // ----------------- Raw DTOs matching sample JSONL -----------------
    public static class RawReview {
        public Long hotelId;
        public String platform;
        public String hotelName;
        public Comment comment;
        public List<ProviderOverall> overallByProviders;
    }

    public static class Comment {
        public Boolean isShowReviewResponse;
        public Long hotelReviewId;
        public Integer providerId;
        public Double rating;
        public String checkInDateMonthAndYear;
        public String reviewDate;
        public String reviewTitle;
        public String reviewComments;
        public String reviewPositives;
        public String reviewNegatives;
        public String translateSource;
        public ReviewerInfo reviewerInfo;
    }

    public static class ReviewerInfo {
        public String countryName;
        public String displayMemberName;
        public String flagName;
        public String reviewGroupName;
    }

    public static class ProviderOverall {
        public Integer providerId;
        public String provider;
        public Double overallScore;
        public Integer reviewCount;
        public Map<String, Double> grades;
    }
}
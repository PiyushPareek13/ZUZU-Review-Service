package com.zuzu.reviews.app;

import com.zuzu.reviews.usecase.IngestFilesUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class StartupRunner implements ApplicationRunner {
    private final IngestFilesUseCase useCase;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // Simple default run: ingest yesterday for all providers.
        LocalDate day = LocalDate.now().minusDays(1);
        useCase.ingestRangeForAllProviders(day, day);
    }
}
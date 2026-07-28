package com.example.youth_housing_finance.infrastructure.persistence.loan;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class LegalDongCodeSeedInitializer implements ApplicationRunner {

    private static final String SEED_PATH = "seed/legal-dong-codes.tsv";
    private static final int BATCH_SIZE = 1_000;
    private static final String INSERT_SQL = """
            INSERT INTO legal_dong_code (code, name)
            VALUES (?, ?)
            """;

    private final LegalDongCodeJpaRepository repository;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(SEED_PATH).getInputStream(),
                StandardCharsets.UTF_8))) {
            List<Object[]> batch = new ArrayList<>(BATCH_SIZE);

            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                batch.add(toColumns(line));
                if (batch.size() == BATCH_SIZE) {
                    jdbcTemplate.batchUpdate(INSERT_SQL, batch);
                    batch.clear();
                }
            }

            if (!batch.isEmpty()) {
                jdbcTemplate.batchUpdate(INSERT_SQL, batch);
            }
        } catch (IOException e) {
            throw new IllegalStateException(
                    "법정동코드 Seed를 읽을 수 없습니다: " + SEED_PATH,
                    e);
        }
    }

    private Object[] toColumns(String line) {
        String[] columns = line.split("\t", 2);
        if (columns.length != 2) {
            throw new IllegalStateException("잘못된 법정동코드 Seed 행: " + line);
        }

        return columns;
    }
}

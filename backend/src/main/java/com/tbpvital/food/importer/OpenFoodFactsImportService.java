
package com.tbpvital.food.importer;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.zip.GZIPInputStream;

@Service
public class OpenFoodFactsImportService {

    private static final Logger log =
            LoggerFactory.getLogger(OpenFoodFactsImportService.class);

    private static final int BATCH_SIZE = 500;

    private static final String SOURCE = "OPEN_FOOD_FACTS";

    private static final BigDecimal KJ_PER_KCAL =
            new BigDecimal("4.184");

    private static final String INSERT_SQL = """
            INSERT INTO foods (
                name,
                calories,
                protein,
                carbohydrates,
                fat,
                source,
                external_id,
                barcode
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    public OpenFoodFactsImportService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public ImportReport importFile(Path filePath) throws Exception {

        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IllegalArgumentException(
                    "Fișierul nu există: " + filePath
            );
        }

        long scanned = 0;
        long inserted = 0;
        long skipped = 0;
        long duplicates = 0;

        ArrayList<FoodRow> batch = new ArrayList<>(BATCH_SIZE);

        CSVFormat format = CSVFormat.TDF.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(true)
                .build();

        try (
                Reader reader = createReader(filePath);
                CSVParser parser = new CSVParser(reader, format)
        ) {
            Map<String, Integer> headers = parser.getHeaderMap();

            validateHeaders(headers);

            log.info("Încep importul Open Food Facts din: {}", filePath);

            for (CSVRecord record : parser) {

                scanned++;

                FoodRow row = parseRecord(record);

                if (row == null) {
                    skipped++;
                    continue;
                }

                batch.add(row);

                if (batch.size() >= BATCH_SIZE) {

                    BatchResult result = saveBatch(batch);

                    inserted += result.inserted();
                    duplicates += result.duplicates();

                    batch.clear();
                }

                if (scanned % 10000 == 0) {
                    log.info(
                            "Procesate: {}, inserate: {}, invalide: {}, duplicate: {}",
                            scanned,
                            inserted,
                            skipped,
                            duplicates
                    );
                }
            }

            if (!batch.isEmpty()) {

                BatchResult result = saveBatch(batch);

                inserted += result.inserted();
                duplicates += result.duplicates();

                batch.clear();
            }
        }

        ImportReport report = new ImportReport(
                scanned,
                inserted,
                skipped,
                duplicates
        );

        log.info(
                "Import terminat. Citite: {}, inserate: {}, invalide: {}, duplicate: {}",
                report.scanned(),
                report.inserted(),
                report.skipped(),
                report.duplicates()
        );

        return report;
    }

    private Reader createReader(Path filePath) throws Exception {

        InputStream input = Files.newInputStream(filePath);

        if (filePath.toString().endsWith(".gz")) {
            input = new GZIPInputStream(input);
        }

        return new BufferedReader(
                new InputStreamReader(input, StandardCharsets.UTF_8)
        );
    }

    private void validateHeaders(Map<String, Integer> headers) {

        String[] requiredHeaders = {
                "code",
                "product_name",
                "proteins_100g",
                "carbohydrates_100g",
                "fat_100g"
        };

        for (String header : requiredHeaders) {
            if (!headers.containsKey(header)) {
                throw new IllegalArgumentException(
                        "Lipsește coloana obligatorie: " + header
                );
            }
        }

        boolean hasEnergy =
                headers.containsKey("energy-kcal_100g")
                || headers.containsKey("energy-kj_100g")
                || headers.containsKey("energy_100g");

        if (!hasEnergy) {
            throw new IllegalArgumentException(
                    "Lipsește coloana pentru energie."
            );
        }
    }

    private FoodRow parseRecord(CSVRecord record) {

        try {

            String code = clean(record.get("code"));
            String name = clean(record.get("product_name"));

            if (code == null || name == null) {
                return null;
            }

            if (name.length() > 150 || code.length() > 50) {
                return null;
            }

            BigDecimal calories = getCalories(record);

            BigDecimal protein = parseDecimal(
                    record.get("proteins_100g")
            );

            BigDecimal carbohydrates = parseDecimal(
                    record.get("carbohydrates_100g")
            );

            BigDecimal fat = parseDecimal(
                    record.get("fat_100g")
            );

            if (!isValidNutrition(
                    calories,
                    protein,
                    carbohydrates,
                    fat
            )) {
                return null;
            }

            return new FoodRow(
                    name,
                    round(calories),
                    round(protein),
                    round(carbohydrates),
                    round(fat),
                    code
            );

        } catch (Exception exception) {
            return null;
        }
    }

    private BigDecimal getCalories(CSVRecord record) {

        BigDecimal kcal = getOptionalDecimal(
                record,
                "energy-kcal_100g"
        );

        if (kcal != null) {
            return kcal;
        }

        BigDecimal kj = getOptionalDecimal(
                record,
                "energy-kj_100g"
        );

        if (kj == null) {
            kj = getOptionalDecimal(record, "energy_100g");
        }

        if (kj == null) {
            return null;
        }

        return kj.divide(
                KJ_PER_KCAL,
                4,
                RoundingMode.HALF_UP
        );
    }

    private BigDecimal getOptionalDecimal(
            CSVRecord record,
            String column
    ) {

        if (!record.isMapped(column)) {
            return null;
        }

        return parseDecimal(record.get(column));
    }

    private BigDecimal parseDecimal(String value) {

        String cleaned = clean(value);

        if (cleaned == null) {
            return null;
        }

        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

private String clean(String value) {

    if (value == null) {
        return null;
    }

    // Eliminam caracterele NUL care nu sunt acceptate de PostgreSQL.
    String cleaned = value
            .replace(String.valueOf((char) 0), "")
            .trim();

    return cleaned.isEmpty() ? null : cleaned;
}
    private boolean isValidNutrition(
            BigDecimal calories,
            BigDecimal protein,
            BigDecimal carbohydrates,
            BigDecimal fat
    ) {

        if (calories == null
                || protein == null
                || carbohydrates == null
                || fat == null) {
            return false;
        }

        BigDecimal maxCalories = new BigDecimal("900");
        BigDecimal maxMacro = new BigDecimal("100");
        BigDecimal maxTotalMacros = new BigDecimal("100");
        BigDecimal one = BigDecimal.ONE;

        if (calories.signum() < 0
                || calories.compareTo(maxCalories) > 0) {
            return false;
        }

        if (!isValidMacro(protein, maxMacro)
                || !isValidMacro(carbohydrates, maxMacro)
                || !isValidMacro(fat, maxMacro)) {
            return false;
        }

        BigDecimal totalMacros = protein
                .add(carbohydrates)
                .add(fat);

        if (totalMacros.compareTo(maxTotalMacros) > 0) {
            return false;
        }

        // Eliminăm valorile evident contradictorii.
        if (calories.compareTo(BigDecimal.ZERO) == 0
                && totalMacros.compareTo(one) > 0) {
            return false;
        }

        return true;
    }

    private boolean isValidMacro(
            BigDecimal value,
            BigDecimal maximum
    ) {

        return value.signum() >= 0
                && value.compareTo(maximum) <= 0;
    }

    private BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BatchResult saveBatch(ArrayList<FoodRow> batch) {

        String values = String.join(", ", java.util.Collections.nCopies(
                batch.size(), "(?, ?, ?, ?, ?, ?, ?, ?)"
        ));
        String sql = "INSERT INTO foods (name, calories, protein, carbohydrates, fat, source, external_id, barcode) "
                + "VALUES " + values + " ON CONFLICT DO NOTHING";

        int inserted = jdbcTemplate.update(sql, statement -> {
            int parameterIndex = 1;
            for (FoodRow row : batch) {
                statement.setString(parameterIndex++, row.name());
                statement.setBigDecimal(parameterIndex++, row.calories());
                statement.setBigDecimal(parameterIndex++, row.protein());
                statement.setBigDecimal(parameterIndex++, row.carbohydrates());
                statement.setBigDecimal(parameterIndex++, row.fat());
                statement.setString(parameterIndex++, SOURCE);
                statement.setString(parameterIndex++, row.code());
                statement.setString(parameterIndex++, row.code());
            }
        });

        return new BatchResult(inserted, batch.size() - inserted);
    }

    private record FoodRow(
            String name,
            BigDecimal calories,
            BigDecimal protein,
            BigDecimal carbohydrates,
            BigDecimal fat,
            String code
    ) {}

    private record BatchResult(
            int inserted,
            int duplicates
    ) {}

    public record ImportReport(
            long scanned,
            long inserted,
            long skipped,
            long duplicates
    ) {}
}

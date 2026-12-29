package com.tbpvital.food.importer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class OpenFoodFactsImportServiceIntegrationTests {

    @Autowired
    private OpenFoodFactsImportService importService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @TempDir
    Path tempDir;

    private String uniqueCode() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String header() {
        return "code\tproduct_name\tenergy-kcal_100g"
                + "\tproteins_100g\tcarbohydrates_100g\tfat_100g\n";
    }

    private String row(
            String code,
            String name,
            String calories,
            String protein,
            String carbohydrates,
            String fat
    ) {
        return code + "\t" + name + "\t" + calories + "\t"
                + protein + "\t" + carbohydrates + "\t" + fat + "\n";
    }

    private long countByBarcode(String barcode) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM foods WHERE barcode = ?",
                Long.class,
                barcode
        );
    }

    @Test
    void importsValidProductsAndSkipsInvalidProducts() throws Exception {

        String validCode = uniqueCode();
        String invalidCode = uniqueCode();

        String content = header()
                + row(validCode, "Produs valid test", "150.456",
                "10.123", "20.456", "5.123")
                + row(invalidCode, "Produs invalid test", "-10",
                "10", "20", "5");

        Path file = tempDir.resolve("products.tsv");
        Files.writeString(file, content, StandardCharsets.UTF_8);

        OpenFoodFactsImportService.ImportReport report =
                importService.importFile(file);

        assertEquals(2, report.scanned());
        assertEquals(1, report.inserted());
        assertEquals(1, report.skipped());
        assertEquals(0, report.duplicates());

        assertEquals(1, countByBarcode(validCode));
        assertEquals(0, countByBarcode(invalidCode));

        BigDecimal calories = jdbcTemplate.queryForObject(
                "SELECT calories FROM foods WHERE barcode = ?",
                BigDecimal.class,
                validCode
        );

        assertEquals(new BigDecimal("150.46"), calories);
    }

    @Test
    void convertsKilojoulesToKilocalories() throws Exception {

        String code = uniqueCode();

        String customHeader = "code\tproduct_name\tenergy-kj_100g"
                + "\tproteins_100g\tcarbohydrates_100g\tfat_100g\n";

        String content = customHeader
                + row(code, "Produs kJ test", "418.4",
                "10", "10", "5");

        Path file = tempDir.resolve("products-kj.tsv");
        Files.writeString(file, content, StandardCharsets.UTF_8);

        OpenFoodFactsImportService.ImportReport report =
                importService.importFile(file);

        assertEquals(1, report.inserted());

        BigDecimal calories = jdbcTemplate.queryForObject(
                "SELECT calories FROM foods WHERE barcode = ?",
                BigDecimal.class,
                code
        );

        assertEquals(new BigDecimal("100.00"), calories);
    }

    @Test
    void duplicateBarcodesAreNotInsertedTwice() throws Exception {

        String code = uniqueCode();

        String content = header()
                + row(code, "Produs duplicat A", "100",
                "10", "10", "5")
                + row(code, "Produs duplicat B", "200",
                "20", "20", "10");

        Path file = tempDir.resolve("duplicates.tsv");
        Files.writeString(file, content, StandardCharsets.UTF_8);

        OpenFoodFactsImportService.ImportReport report =
                importService.importFile(file);

        assertEquals(2, report.scanned());
        assertEquals(1, report.inserted());
        assertEquals(1, report.duplicates());
        assertEquals(0, report.skipped());

        assertEquals(1, countByBarcode(code));
    }

    @Test
    void importsGzipFiles() throws Exception {

        String code = uniqueCode();

        String content = header()
                + row(code, "Produs gzip test", "250",
                "15", "30", "8");

        Path file = tempDir.resolve("products.tsv.gz");

        try (OutputStream output = new GZIPOutputStream(
                Files.newOutputStream(file))) {

            output.write(content.getBytes(StandardCharsets.UTF_8));
        }

        OpenFoodFactsImportService.ImportReport report =
                importService.importFile(file);

        assertEquals(1, report.scanned());
        assertEquals(1, report.inserted());
        assertEquals(1, countByBarcode(code));
    }

    @Test
    void importsProductsInMultipleBatches() throws Exception {

        int numberOfProducts = 501;

        StringBuilder content = new StringBuilder(header());

        String prefix = uniqueCode();

        for (int i = 0; i < numberOfProducts; i++) {

            content.append(row(
                    prefix + i,
                    "Produs batch " + i,
                    "100",
                    "10",
                    "10",
                    "5"
            ));
        }

        Path file = tempDir.resolve("large-products.tsv");
        Files.writeString(file, content, StandardCharsets.UTF_8);

        OpenFoodFactsImportService.ImportReport report =
                importService.importFile(file);

        assertEquals(numberOfProducts, report.scanned());
        assertEquals(numberOfProducts, report.inserted());
        assertEquals(0, report.skipped());
        assertEquals(0, report.duplicates());

        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM foods WHERE source = 'OPEN_FOOD_FACTS'"
                        + " AND external_id LIKE ?",
                Long.class,
                prefix + "%"
        );

        assertEquals(numberOfProducts, count);
    }

    @Test
    void missingRequiredHeadersAreRejected() throws Exception {

        String content = "code\tproduct_name\tproteins_100g\n"
                + "123456\tProdus test\t10\n";

        Path file = tempDir.resolve("invalid-headers.tsv");
        Files.writeString(file, content, StandardCharsets.UTF_8);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> importService.importFile(file)
        );

        assertTrue(exception.getMessage().contains("Lipsește coloana"));
    }

    @Test
    void missingFileIsRejected() {

        Path file = tempDir.resolve("missing.tsv");

        assertThrows(
                IllegalArgumentException.class,
                () -> importService.importFile(file)
        );
    }
}

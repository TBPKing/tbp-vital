
package com.tbpvital.food.importer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
@ConditionalOnProperty(
        name = "app.food-import.enabled",
        havingValue = "true"
)
public class OpenFoodFactsImportRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(OpenFoodFactsImportRunner.class);

    private final OpenFoodFactsImportService importService;

    @Value("${app.food-import.file:}")
    private String filePath;

    public OpenFoodFactsImportRunner(
            OpenFoodFactsImportService importService
    ) {
        this.importService = importService;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException(
                    "Trebuie configurat app.food-import.file"
            );
        }

        log.info("Pornire import Open Food Facts.");

        OpenFoodFactsImportService.ImportReport report =
                importService.importFile(Path.of(filePath));

        log.info(
                "Rezultat import: {} produse citite, " +
                        "{} inserate, {} invalide, {} duplicate.",
                report.scanned(),
                report.inserted(),
                report.skipped(),
                report.duplicates()
        );
    }
}

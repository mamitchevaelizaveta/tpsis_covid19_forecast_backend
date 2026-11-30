package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.DataApi;
import by.rnpcmt.forecasting.controller.model.ImportResultDto;
import by.rnpcmt.forecasting.data.entity.DataSourceData;
import by.rnpcmt.forecasting.data.repository.DataSourceRepository;
import by.rnpcmt.forecasting.dto.RawEpidemRecord;
import by.rnpcmt.forecasting.service.DataImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
public class DataController implements DataApi {

    private final DataImportService dataImportService;
    private final DataSourceRepository dataSourceRepository;

    public DataController(DataImportService dataImportService,
                          DataSourceRepository dataSourceRepository) {
        this.dataImportService = dataImportService;
        this.dataSourceRepository = dataSourceRepository;
    }

    @Override
    public ResponseEntity<ImportResultDto> dataUploadPost(MultipartFile file, String sourceType) {
        // Упрощённая реализация: ожидаем CSV без заголовка
        // Формат строки: region,date,newCases,newDeaths
        ImportResultDto result = new ImportResultDto();
        try {
            List<RawEpidemRecord> records = parseCsv(file);
            DataSourceData source = dataSourceRepository.findByType(sourceType).stream()
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Источник типа " + sourceType + " не найден"));

            dataImportService.importData(records, source.getId());
            result.setSuccess(true);
            result.setRecordsImported(records.size());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            result.setSuccess(false);
            result.setRecordsImported(0);
            result.setErrors(List.of(e.getMessage()));
            return ResponseEntity.badRequest().body(result);
        }
    }

    private List<RawEpidemRecord> parseCsv(MultipartFile file) throws Exception {
        try (var reader = new java.io.BufferedReader(
                new java.io.InputStreamReader(file.getInputStream()))) {
            return reader.lines()
                    .filter(l -> !l.isBlank())
                    .map(l -> l.split(","))
                    .map(parts -> new RawEpidemRecord(
                            parts[0].trim(),
                            LocalDate.parse(parts[1].trim()),
                            Integer.parseInt(parts[2].trim()),
                            Integer.parseInt(parts[3].trim())))
                    .toList();
        }
    }
}
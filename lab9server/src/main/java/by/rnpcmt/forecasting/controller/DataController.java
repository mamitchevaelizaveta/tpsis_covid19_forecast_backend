package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.DataApi;
import by.rnpcmt.forecasting.controller.model.ImportMetadataDto;
import by.rnpcmt.forecasting.controller.model.ImportResultDto;
import by.rnpcmt.forecasting.data.repository.ImportMetadataRepository;
import by.rnpcmt.forecasting.service.DataImportService;
import by.rnpcmt.forecasting.service.ImportOutcome;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
public class DataController implements DataApi {

    private final DataImportService dataImportService;
    private final ImportMetadataRepository importMetadataRepository;

    public DataController(DataImportService dataImportService,
                          ImportMetadataRepository importMetadataRepository) {
        this.dataImportService = dataImportService;
        this.importMetadataRepository = importMetadataRepository;
    }

    @Override
    public ResponseEntity<ImportResultDto> dataUploadPost(MultipartFile file, String sourceType) {
        ImportOutcome outcome = dataImportService.importData(file, sourceType);
        ImportResultDto result = new ImportResultDto();
        result.setSuccess(outcome.success());
        result.setRecordsImported(outcome.recordsImported());
        result.setErrors(outcome.errors());
        return ResponseEntity.ok(result);
    }

    @Override
    public ResponseEntity<List<ImportMetadataDto>> dataImportsGet() {
        List<ImportMetadataDto> items = importMetadataRepository.findAllByOrderByImportedAtDesc().stream()
                .map(DtoMapper::toImportMetadataDto)
                .toList();
        return ResponseEntity.ok(items);
    }
}

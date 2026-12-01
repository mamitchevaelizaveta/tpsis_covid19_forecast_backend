package by.rnpcmt.forecasting.controller;

import by.rnpcmt.forecasting.controller.api.ReportsApi;
import by.rnpcmt.forecasting.service.ExportResult;
import by.rnpcmt.forecasting.service.ReportsService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportsController implements ReportsApi {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @Override
    public ResponseEntity<Resource> reportsForecastIdGet(Long id, String format) {
        ExportResult export = reportsService.export(id, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + export.fileName() + "\"")
                .contentType(MediaType.parseMediaType(export.contentType()))
                .contentLength(export.content().length)
                .body(new ByteArrayResource(export.content()));
    }
}

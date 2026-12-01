package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.ForecastModelData;
import by.rnpcmt.forecasting.data.entity.ForecastResultData;
import by.rnpcmt.forecasting.data.entity.ForecastRunData;
import by.rnpcmt.forecasting.data.entity.ModelType;
import by.rnpcmt.forecasting.data.entity.RegionData;
import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.ForecastResultRepository;
import by.rnpcmt.forecasting.exception.BusinessRuleException;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportsServiceTest {

    @Mock
    private ForecastingService forecastingService;
    @Mock
    private ForecastResultRepository forecastResultRepository;

    private ReportsService service;
    private ForecastRunData run;

    @BeforeEach
    void setUp() {
        service = new ReportsService(forecastingService, forecastResultRepository);

        RegionData region = new RegionData();
        region.setName("Minsk");

        ForecastModelData model = new ForecastModelData();
        model.setModelType(ModelType.ARIMA);

        UserData user = new UserData();
        user.setLogin("analyst");

        run = new ForecastRunData();
        run.setId(5L);
        run.setRegion(region);
        run.setModel(model);
        run.setUser(user);
        run.setCreatedAt(LocalDateTime.of(2024, 1, 1, 12, 0));
        run.setHorizon(2);
        run.setRmse(1.5);
        run.setMape(4.0);
        run.setMae(1.0);
        run.setAic(50.0);

        when(forecastingService.findRun(5L)).thenReturn(run);
    }

    @Test
    void exportsCsv() {
        when(forecastResultRepository.findByRunIdOrderByForecastDateAsc(5L))
                .thenReturn(points());

        ExportResult result = service.export(5L, "csv");

        assertEquals("text/csv; charset=UTF-8", result.contentType());
        assertEquals("forecast_5.csv", result.fileName());
        String content = new String(result.content(), StandardCharsets.UTF_8);
        assertTrue(content.contains("2024-01-02;10.0;8.0;12.0"));
        assertTrue(content.contains("2024-01-03;20.0;18.0;22.0"));
    }

    @Test
    void exportsXlsx() throws Exception {
        when(forecastResultRepository.findByRunIdOrderByForecastDateAsc(5L))
                .thenReturn(points());

        ExportResult result = service.export(5L, "XLSX");

        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                result.contentType());
        assertEquals("forecast_5.xlsx", result.fileName());
        try (XSSFWorkbook workbook = new XSSFWorkbook(
                new ByteArrayInputStream(result.content()))) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals(3, sheet.getPhysicalNumberOfRows());
            assertEquals("2024-01-02", sheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals(10.0, sheet.getRow(1).getCell(1).getNumericCellValue());
        }
    }

    @Test
    void exportsPdf() {
        when(forecastResultRepository.findByRunIdOrderByForecastDateAsc(5L))
                .thenReturn(points());

        ExportResult result = service.export(5L, "pdf");

        assertEquals("application/pdf", result.contentType());
        assertEquals("forecast_5.pdf", result.fileName());
        String header = new String(result.content(), 0, 4, StandardCharsets.US_ASCII);
        assertEquals("%PDF", header);
    }

    @Test
    void defaultsToCsvWhenFormatIsNull() {
        when(forecastResultRepository.findByRunIdOrderByForecastDateAsc(5L))
                .thenReturn(List.of());

        ExportResult result = service.export(5L, null);

        assertEquals("forecast_5.csv", result.fileName());
        assertTrue(result.content().length > 0);
    }

    @Test
    void rejectsUnknownFormat() {
        when(forecastResultRepository.findByRunIdOrderByForecastDateAsc(5L))
                .thenReturn(List.of());

        assertThrows(BusinessRuleException.class, () -> service.export(5L, "XML"));
    }

    private List<ForecastResultData> points() {
        ForecastResultData first = new ForecastResultData();
        first.setForecastDate(LocalDate.of(2024, 1, 2));
        first.setValue(10.0);
        first.setLowerBound(8.0);
        first.setUpperBound(12.0);

        ForecastResultData second = new ForecastResultData();
        second.setForecastDate(LocalDate.of(2024, 1, 3));
        second.setValue(20.0);
        second.setLowerBound(18.0);
        second.setUpperBound(22.0);

        return List.of(first, second);
    }
}

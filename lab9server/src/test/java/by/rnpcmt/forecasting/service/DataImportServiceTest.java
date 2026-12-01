package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.DataSourceData;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ImportMetadataData;
import by.rnpcmt.forecasting.data.entity.RegionData;
import by.rnpcmt.forecasting.data.repository.DataSourceRepository;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.ImportMetadataRepository;
import by.rnpcmt.forecasting.data.repository.RegionRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataImportServiceTest {

    @Mock
    private FactDataRepository factDataRepository;
    @Mock
    private RegionRepository regionRepository;
    @Mock
    private DataSourceRepository dataSourceRepository;
    @Mock
    private ImportMetadataRepository importMetadataRepository;
    @Mock
    private NotificationService notificationService;

    private DataImportService service;
    private RegionData region;
    private DataSourceData source;

    @BeforeEach
    void setUp() {
        service = new DataImportService(factDataRepository, regionRepository, dataSourceRepository,
                importMetadataRepository, notificationService, new ObjectMapper());

        region = new RegionData();
        region.setId(1L);
        region.setName("Minsk");

        source = new DataSourceData();
        source.setId(10L);
        source.setType("CSV");
    }

    @Test
    void rejectsNullFile() {
        ImportOutcome outcome = service.importData(null, "CSV");

        assertFalse(outcome.success());
        assertEquals(0, outcome.recordsImported());
        assertFalse(outcome.errors().isEmpty());
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.csv",
                "text/csv", new byte[0]);

        ImportOutcome outcome = service.importData(file, "CSV");

        assertFalse(outcome.success());
        assertEquals(0, outcome.recordsImported());
    }

    @Test
    void importsCsvWithHeaderAndBothDateFormats() {
        stubSuccessfulImport("CSV");
        String csv = "region,date,newCases,newDeaths\n"
                + "Minsk,2024-01-01,10,1\n"
                + "Minsk,02.01.2024,20,2\n";
        MockMultipartFile file = file("data.csv", "text/csv", csv);

        ImportOutcome outcome = service.importData(file, "csv");

        assertTrue(outcome.success());
        assertEquals(2, outcome.recordsImported());
        assertTrue(outcome.errors().isEmpty());

        ArgumentCaptor<FactData> captor = ArgumentCaptor.forClass(FactData.class);
        verify(factDataRepository, times(2)).save(captor.capture());
        List<FactData> saved = captor.getAllValues();
        assertEquals(LocalDate.of(2024, 1, 1), saved.get(0).getDate());
        assertEquals(10, saved.get(0).getNewCases());
        assertEquals(LocalDate.of(2024, 1, 2), saved.get(1).getDate());
        assertEquals(20, saved.get(1).getNewCases());
        assertNotNull(source.getLastSyncDate());
        verify(notificationService).notifyDataLoaded(contains("CSV"));
    }

    @Test
    void skipsUtf8BomInCsvHeader() {
        stubSuccessfulImport("CSV");
        String csv = "\uFEFFregion,date,newCases,newDeaths\nMinsk,2024-01-01,5,0\n";
        MockMultipartFile file = file("bom.csv", "text/csv", csv);

        ImportOutcome outcome = service.importData(file, "CSV");

        assertTrue(outcome.success());
        assertEquals(1, outcome.recordsImported());
        verify(factDataRepository).save(any(FactData.class));
    }

    @Test
    void skipsDuplicateRows() {
        stubSuccessfulImport("CSV");
        when(factDataRepository.existsByRegionIdAndSourceIdAndDate(anyLong(), anyLong(), any()))
                .thenReturn(true);
        MockMultipartFile file = file("duplicate.csv", "text/csv",
                "Minsk,2024-01-01,10,1\n");

        ImportOutcome outcome = service.importData(file, "CSV");

        assertTrue(outcome.success());
        assertEquals(0, outcome.recordsImported());
        verify(factDataRepository, never()).save(any());
        verify(notificationService).notifyDataLoaded(anyString());
    }

    @Test
    void rejectsCsvWithNegativeValues() {
        MockMultipartFile file = file("invalid.csv", "text/csv",
                "Minsk,2024-01-01,-1,0\n");

        ImportOutcome outcome = service.importData(file, "CSV");

        assertFalse(outcome.success());
        assertEquals(0, outcome.recordsImported());
        assertFalse(outcome.errors().isEmpty());
        verify(factDataRepository, never()).save(any());
        verify(importMetadataRepository).save(any(ImportMetadataData.class));
        verify(notificationService, never()).notifyDataLoaded(anyString());
    }

    @Test
    void rejectsMalformedCsv() {
        MockMultipartFile file = file("broken.csv", "text/csv",
                "Minsk,2024-01-01,10\n");

        ImportOutcome outcome = service.importData(file, "CSV");

        assertFalse(outcome.success());
        assertEquals(0, outcome.recordsImported());
        verify(importMetadataRepository).save(any(ImportMetadataData.class));
    }

    @Test
    void importsJsonDetectedByFileName() {
        stubSuccessfulImport("JSON");
        String json = "[{\"region\":\"Minsk\",\"date\":\"2024-01-01\","
                + "\"newCases\":10,\"newDeaths\":1}]";
        MockMultipartFile file = file("data.json", "application/json", json);

        ImportOutcome outcome = service.importData(file, null);

        assertTrue(outcome.success());
        assertEquals(1, outcome.recordsImported());
        verify(factDataRepository).save(any(FactData.class));
        verify(notificationService).notifyDataLoaded(contains("JSON"));
    }

    @Test
    void importsXlsxDetectedByFileName() throws Exception {
        stubSuccessfulImport("XLSX");
        MockMultipartFile file = new MockMultipartFile("file", "data.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes());

        ImportOutcome outcome = service.importData(file, null);

        assertTrue(outcome.success());
        assertEquals(1, outcome.recordsImported());
        verify(factDataRepository).save(any(FactData.class));
        verify(notificationService).notifyDataLoaded(contains("XLSX"));
    }

    @Test
    void fallsBackToCsvForUnknownTypeAndFileName() {
        stubSuccessfulImport("CSV");
        MockMultipartFile file = file("data.bin", "application/octet-stream",
                "Minsk,2024-01-01,10,1\n");

        ImportOutcome outcome = service.importData(file, "XML");

        assertTrue(outcome.success());
        assertEquals(1, outcome.recordsImported());
    }

    private void stubSuccessfulImport(String type) {
        when(regionRepository.findByName("Minsk")).thenReturn(Optional.of(region));
        when(dataSourceRepository.findFirstByType(type)).thenReturn(Optional.of(source));
        when(importMetadataRepository.save(any(ImportMetadataData.class))).thenAnswer(invocation -> {
            ImportMetadataData metadata = invocation.getArgument(0);
            if (metadata.getId() == null) {
                metadata.setId(100L);
            }
            return metadata;
        });
        when(factDataRepository.existsByRegionIdAndSourceIdAndDate(anyLong(), anyLong(), any()))
                .thenReturn(false);
    }

    private MockMultipartFile file(String name, String contentType, String content) {
        return new MockMultipartFile("file", name, contentType,
                content.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] xlsxBytes() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Data");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("region");
            header.createCell(1).setCellValue("date");
            header.createCell(2).setCellValue("newCases");
            header.createCell(3).setCellValue("newDeaths");

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("Minsk");
            row.createCell(1).setCellValue("2024-01-01");
            row.createCell(2).setCellValue("10");
            row.createCell(3).setCellValue("1");

            workbook.write(out);
            return out.toByteArray();
        }
    }
}

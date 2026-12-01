package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.DataSourceData;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.ImportMetadataData;
import by.rnpcmt.forecasting.data.entity.RegionData;
import by.rnpcmt.forecasting.data.repository.DataSourceRepository;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.ImportMetadataRepository;
import by.rnpcmt.forecasting.data.repository.RegionRepository;
import by.rnpcmt.forecasting.dto.RawEpidemRecord;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class DataImportService {

    private static final DateTimeFormatter RU_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final List<String> FILE_TYPES = List.of("CSV", "XLSX", "JSON");

    private final FactDataRepository factDataRepository;
    private final RegionRepository regionRepository;
    private final DataSourceRepository dataSourceRepository;
    private final ImportMetadataRepository importMetadataRepository;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public DataImportService(FactDataRepository factDataRepository,
                             RegionRepository regionRepository,
                             DataSourceRepository dataSourceRepository,
                             ImportMetadataRepository importMetadataRepository,
                             NotificationService notificationService,
                             ObjectMapper objectMapper) {
        this.factDataRepository = factDataRepository;
        this.regionRepository = regionRepository;
        this.dataSourceRepository = dataSourceRepository;
        this.importMetadataRepository = importMetadataRepository;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ImportOutcome importData(MultipartFile file, String sourceType) {
        if (file == null || file.isEmpty()) {
            return new ImportOutcome(false, 0, List.of("Файл не передан или пуст"));
        }

        String type = resolveType(sourceType, file.getOriginalFilename());
        List<RawEpidemRecord> records;
        try {
            records = parse(file, type);
        } catch (Exception e) {
            saveFailedMetadata(type, file.getOriginalFilename(), 0,
                    "Не удалось разобрать файл: " + e.getMessage());
            return new ImportOutcome(false, 0, List.of("Не удалось разобрать файл: " + e.getMessage()));
        }

        List<String> errors = validate(records);
        if (!errors.isEmpty()) {
            saveFailedMetadata(type, file.getOriginalFilename(), records.size(),
                    String.join("; ", errors));
            return new ImportOutcome(false, 0, errors);
        }

        DataSourceData source = resolveSource(type, file.getOriginalFilename());
        LocalDateTime now = LocalDateTime.now();

        ImportMetadataData metadata = new ImportMetadataData();
        metadata.setSource(source);
        metadata.setSourceType(type);
        metadata.setFileName(file.getOriginalFilename());
        metadata.setImportedAt(now);
        metadata.setRecordsCount(records.size());
        metadata.setStatus("SUCCESS");
        metadata = importMetadataRepository.save(metadata);

        int imported = 0;
        for (RawEpidemRecord raw : records) {
            RegionData region = regionRepository.findByName(raw.getRegion())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Регион не найден: " + raw.getRegion()));

            boolean duplicate = factDataRepository.existsByRegionIdAndSourceIdAndDate(
                    region.getId(), source.getId(), raw.getDate());
            if (duplicate) {
                continue;
            }

            FactData fact = new FactData();
            fact.setRegion(region);
            fact.setSource(source);
            fact.setImportMetadata(metadata);
            fact.setDate(raw.getDate());
            fact.setNewCases(raw.getNewCases());
            fact.setNewDeaths(raw.getNewDeaths());
            factDataRepository.save(fact);
            imported++;
        }

        metadata.setRecordsCount(imported);
        importMetadataRepository.save(metadata);

        source.setLastSyncDate(now);
        dataSourceRepository.save(source);

        notificationService.notifyDataLoaded(type + " (" + file.getOriginalFilename() + ")");

        return new ImportOutcome(true, imported, List.of());
    }

    private void saveFailedMetadata(String type, String fileName, int count, String error) {
        ImportMetadataData metadata = new ImportMetadataData();
        metadata.setSourceType(type);
        metadata.setFileName(fileName);
        metadata.setImportedAt(LocalDateTime.now());
        metadata.setRecordsCount(count);
        metadata.setStatus("FAILED");
        metadata.setErrorMessage(error);
        importMetadataRepository.save(metadata);
    }

    private String resolveType(String sourceType, String fileName) {
        if (sourceType != null && FILE_TYPES.contains(sourceType.toUpperCase(Locale.ROOT))) {
            return sourceType.toUpperCase(Locale.ROOT);
        }
        if (fileName != null) {
            String lower = fileName.toLowerCase(Locale.ROOT);
            if (lower.endsWith(".xlsx")) {
                return "XLSX";
            }
            if (lower.endsWith(".json")) {
                return "JSON";
            }
        }
        return "CSV";
    }

    private DataSourceData resolveSource(String type, String fileName) {
        return dataSourceRepository.findFirstByType(type)
                .orElseGet(() -> {
                    DataSourceData source = new DataSourceData();
                    source.setType(type);
                    source.setPath(fileName != null ? fileName : type);
                    return dataSourceRepository.save(source);
                });
    }

    private List<RawEpidemRecord> parse(MultipartFile file, String type) throws Exception {
        return switch (type) {
            case "XLSX" -> parseXlsx(file.getInputStream());
            case "JSON" -> parseJson(file.getInputStream());
            default -> parseCsv(file.getInputStream());
        };
    }

    private List<RawEpidemRecord> parseCsv(InputStream inputStream) throws Exception {
        List<RawEpidemRecord> records = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                    line = line.substring(1);
                }
                if (line.isBlank()) {
                    continue;
                }
                List<String> parts = splitCsvLine(line);
                if (first) {
                    first = false;
                    if (isHeader(parts)) {
                        continue;
                    }
                }
                if (parts.size() < 4) {
                    throw new IllegalArgumentException("Ожидается 4 столбца: region,date,newCases,newDeaths");
                }
                records.add(new RawEpidemRecord(
                        parts.get(0).trim(),
                        parseDate(parts.get(1).trim()),
                        parseInt(parts.get(2).trim()),
                        parseInt(parts.get(3).trim())));
            }
        }
        return records;
    }

    private List<RawEpidemRecord> parseXlsx(InputStream inputStream) throws Exception {
        List<RawEpidemRecord> records = new ArrayList<>();
        try (XSSFWorkbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            boolean first = true;
            for (Row row : sheet) {
                if (row == null) {
                    continue;
                }
                String region = getCellString(row.getCell(0));
                if (first) {
                    first = false;
                    if (region != null && isHeader(List.of(region))) {
                        continue;
                    }
                }
                if (region == null || region.isBlank()) {
                    continue;
                }
                LocalDate date = getCellDate(row.getCell(1));
                Integer newCases = getCellInteger(row.getCell(2));
                Integer newDeaths = getCellInteger(row.getCell(3));
                records.add(new RawEpidemRecord(region.trim(), date, newCases, newDeaths));
            }
        }
        return records;
    }

    private List<RawEpidemRecord> parseJson(InputStream inputStream) throws Exception {
        List<Map<String, Object>> items = objectMapper.readValue(
                inputStream, new TypeReference<List<Map<String, Object>>>() {
                });
        List<RawEpidemRecord> records = new ArrayList<>();
        for (Map<String, Object> item : items) {
            records.add(new RawEpidemRecord(
                    asString(item.get("region")),
                    parseDate(asString(item.get("date"))),
                    asInteger(item.get("newCases")),
                    asInteger(item.get("newDeaths"))));
        }
        return records;
    }

    private List<String> validate(List<RawEpidemRecord> records) {
        List<String> errors = new ArrayList<>();
        if (records.isEmpty()) {
            errors.add("Файл не содержит записей");
            return errors;
        }
        for (int i = 0; i < records.size(); i++) {
            RawEpidemRecord record = records.get(i);
            int row = i + 1;
            if (record.getRegion() == null || record.getRegion().isBlank()) {
                errors.add("Строка " + row + ": не указан регион");
            }
            if (record.getDate() == null) {
                errors.add("Строка " + row + ": не указана дата");
            }
            if (record.getNewCases() == null || record.getNewCases() < 0) {
                errors.add("Строка " + row + ": некорректное число новых случаев");
            }
            if (record.getNewDeaths() == null || record.getNewDeaths() < 0) {
                errors.add("Строка " + row + ": некорректное число новых смертей");
            }
        }
        return errors;
    }

    private boolean isHeader(List<String> parts) {
        if (parts.isEmpty() || parts.get(0) == null) {
            return false;
        }
        String value = parts.get(0).trim().toLowerCase(Locale.ROOT);
        return value.equals("region") || value.equals("регион") || value.equals("область");
    }

    private List<String> splitCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (c == ',' && !quoted) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());
        return result;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ignored) {
            try {
                return LocalDate.parse(value, RU_DATE);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
    }

    private Integer parseInt(String value) {
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String getCellString(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.STRING) {
            return cell.getStringCellValue();
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return String.valueOf((long) cell.getNumericCellValue());
        }
        return null;
    }

    private LocalDate getCellDate(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        return parseDate(getCellString(cell));
    }

    private Integer getCellInteger(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return (int) cell.getNumericCellValue();
        }
        if (cell.getCellType() == CellType.STRING) {
            return parseInt(cell.getStringCellValue().trim());
        }
        return null;
    }

    private String asString(Object value) {
        return value != null ? value.toString() : null;
    }

    private Integer asInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            return parseInt(value.toString());
        }
        return null;
    }
}

package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.ForecastResultData;
import by.rnpcmt.forecasting.data.entity.ForecastRunData;
import by.rnpcmt.forecasting.data.repository.ForecastResultRepository;
import by.rnpcmt.forecasting.exception.BusinessRuleException;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class ReportsService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ForecastingService forecastingService;
    private final ForecastResultRepository forecastResultRepository;

    public ReportsService(ForecastingService forecastingService,
                          ForecastResultRepository forecastResultRepository) {
        this.forecastingService = forecastingService;
        this.forecastResultRepository = forecastResultRepository;
    }

    @Transactional(readOnly = true)
    public ExportResult export(Long runId, String format) {
        ForecastRunData run = forecastingService.findRun(runId);
        List<ForecastResultData> points =
                forecastResultRepository.findByRunIdOrderByForecastDateAsc(runId);

        String normalized = format == null ? "CSV" : format.toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "XLSX" -> new ExportResult(buildXlsx(run, points),
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "forecast_" + runId + ".xlsx");
            case "PDF" -> new ExportResult(buildPdf(run, points),
                    "application/pdf", "forecast_" + runId + ".pdf");
            case "CSV" -> new ExportResult(buildCsv(run, points),
                    "text/csv; charset=UTF-8", "forecast_" + runId + ".csv");
            default -> throw new BusinessRuleException("Неподдерживаемый формат экспорта: " + format);
        };
    }

    private byte[] buildCsv(ForecastRunData run, List<ForecastResultData> points) {
        StringBuilder sb = new StringBuilder();
        sb.append("Дата;Значение;Нижняя граница;Верхняя граница\n");
        for (ForecastResultData point : points) {
            sb.append(point.getForecastDate().format(DATE)).append(';')
                    .append(point.getValue()).append(';')
                    .append(point.getLowerBound() != null ? point.getLowerBound() : "").append(';')
                    .append(point.getUpperBound() != null ? point.getUpperBound() : "")
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] buildXlsx(ForecastRunData run, List<ForecastResultData> points) {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Forecast");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Дата");
            header.createCell(1).setCellValue("Значение");
            header.createCell(2).setCellValue("Нижняя граница");
            header.createCell(3).setCellValue("Верхняя граница");

            int rowIndex = 1;
            for (ForecastResultData point : points) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(point.getForecastDate().format(DATE));
                row.createCell(1).setCellValue(point.getValue());
                if (point.getLowerBound() != null) {
                    row.createCell(2).setCellValue(point.getLowerBound());
                }
                if (point.getUpperBound() != null) {
                    row.createCell(3).setCellValue(point.getUpperBound());
                }
            }

            for (int i = 0; i < 4; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessRuleException("Не удалось сформировать XLSX: " + e.getMessage());
        }
    }

    private byte[] buildPdf(ForecastRunData run, List<ForecastResultData> points) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
            Paragraph title = new Paragraph("Отчёт по прогнозу №" + run.getId(), titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Регион: " + run.getRegion().getName()));
            document.add(new Paragraph("Модель: " + run.getModel().getModelType().name()));
            document.add(new Paragraph("Аналитик: " + run.getUser().getLogin()));
            document.add(new Paragraph("Дата построения: " + run.getCreatedAt().format(DATETIME)));
            document.add(new Paragraph("Горизонт: " + run.getHorizon() + " дн."));
            document.add(new Paragraph(String.format(Locale.ROOT,
                    "RMSE: %s, MAPE: %s, MAE: %s, AIC: %s",
                    format(run.getRmse()), format(run.getMape()),
                    format(run.getMae()), format(run.getAic()))));
            if (run.getR0() != null) {
                document.add(new Paragraph("R0: " + format(run.getR0())
                        + (run.getRt() != null ? ", Rt: " + format(run.getRt()) : "")));
            }
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(4);
            table.setWidthPercentage(100);
            addHeader(table, "Дата");
            addHeader(table, "Значение");
            addHeader(table, "Нижняя граница");
            addHeader(table, "Верхняя граница");

            for (ForecastResultData point : points) {
                table.addCell(new Phrase(point.getForecastDate().format(DATE)));
                table.addCell(new Phrase(format(point.getValue())));
                table.addCell(new Phrase(format(point.getLowerBound())));
                table.addCell(new Phrase(format(point.getUpperBound())));
            }
            document.add(table);
            document.close();

            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessRuleException("Не удалось сформировать PDF: " + e.getMessage());
        }
    }

    private void addHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private String format(Double value) {
        return value != null ? String.format(Locale.ROOT, "%.4f", value) : "-";
    }
}

package by.rnpcmt.forecasting.service;

import java.util.List;

public record ImportOutcome(boolean success, int recordsImported, List<String> errors) {
}

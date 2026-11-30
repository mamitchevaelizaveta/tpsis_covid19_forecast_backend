package by.rnpcmt.forecasting.service;

import by.rnpcmt.forecasting.data.entity.DataSourceData;
import by.rnpcmt.forecasting.data.entity.FactData;
import by.rnpcmt.forecasting.data.entity.RegionData;
import by.rnpcmt.forecasting.data.repository.DataSourceRepository;
import by.rnpcmt.forecasting.data.repository.FactDataRepository;
import by.rnpcmt.forecasting.data.repository.RegionRepository;
import by.rnpcmt.forecasting.dto.RawEpidemRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DataImportService {

    private final FactDataRepository factDataRepository;
    private final RegionRepository regionRepository;
    private final DataSourceRepository dataSourceRepository;

    public DataImportService(FactDataRepository factDataRepository,
                             RegionRepository regionRepository,
                             DataSourceRepository dataSourceRepository) {
        this.factDataRepository = factDataRepository;
        this.regionRepository = regionRepository;
        this.dataSourceRepository = dataSourceRepository;
    }

    @Transactional
    public void importData(List<RawEpidemRecord> rawRecords, Long sourceId) {
        DataSourceData source = dataSourceRepository.findById(sourceId)
                .orElseThrow(() -> new RuntimeException("Источник не найден: " + sourceId));

        for (RawEpidemRecord raw : rawRecords) {
            RegionData region = regionRepository.findByName(raw.getRegion())
                    .orElseThrow(() -> new RuntimeException("Регион не найден: " + raw.getRegion()));

            FactData fact = new FactData();
            fact.setRegion(region);
            fact.setSource(source);
            fact.setDate(raw.getDate());
            fact.setNewCases(raw.getNewCases());
            fact.setNewDeaths(raw.getNewDeaths());
            factDataRepository.save(fact);
        }
    }
}
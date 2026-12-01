package by.rnpcmt.forecasting.data.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "fact_data")
public class FactData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id", nullable = false)
    private RegionData region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id", nullable = false)
    private DataSourceData source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "import_id")
    private ImportMetadataData importMetadata;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "new_cases", nullable = false)
    private Integer newCases;

    @Column(name = "new_deaths", nullable = false)
    private Integer newDeaths;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public RegionData getRegion() {
        return region;
    }

    public void setRegion(RegionData region) {
        this.region = region;
    }

    public DataSourceData getSource() {
        return source;
    }

    public void setSource(DataSourceData source) {
        this.source = source;
    }

    public ImportMetadataData getImportMetadata() {
        return importMetadata;
    }

    public void setImportMetadata(ImportMetadataData importMetadata) {
        this.importMetadata = importMetadata;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public Integer getNewCases() {
        return newCases;
    }

    public void setNewCases(Integer newCases) {
        this.newCases = newCases;
    }

    public Integer getNewDeaths() {
        return newDeaths;
    }

    public void setNewDeaths(Integer newDeaths) {
        this.newDeaths = newDeaths;
    }
}
package by.rnpcmt.forecasting.dto;

import java.time.LocalDate;

public class RawEpidemRecord {
    private String region;
    private LocalDate date;
    private Integer newCases;
    private Integer newDeaths;

    public RawEpidemRecord() {}

    public RawEpidemRecord(String region, LocalDate date, Integer newCases, Integer newDeaths) {
        this.region = region;
        this.date = date;
        this.newCases = newCases;
        this.newDeaths = newDeaths;
    }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public Integer getNewCases() { return newCases; }
    public void setNewCases(Integer newCases) { this.newCases = newCases; }
    public Integer getNewDeaths() { return newDeaths; }
    public void setNewDeaths(Integer newDeaths) { this.newDeaths = newDeaths; }
}
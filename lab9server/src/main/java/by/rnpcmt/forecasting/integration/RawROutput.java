package by.rnpcmt.forecasting.integration;

import java.util.List;

public class RawROutput {
    private List<Double> predicted;
    private List<Double> susceptible;
    private List<Double> infected;
    private List<Double> recovered;

    public RawROutput() {}
    public RawROutput(List<Double> predicted, List<Double> susceptible,
                      List<Double> infected, List<Double> recovered) {
        this.predicted = predicted;
        this.susceptible = susceptible;
        this.infected = infected;
        this.recovered = recovered;
    }

    public List<Double> getPredicted() { return predicted; }
    public void setPredicted(List<Double> predicted) { this.predicted = predicted; }
    public List<Double> getSusceptible() { return susceptible; }
    public void setSusceptible(List<Double> susceptible) { this.susceptible = susceptible; }
    public List<Double> getInfected() { return infected; }
    public void setInfected(List<Double> infected) { this.infected = infected; }
    public List<Double> getRecovered() { return recovered; }
    public void setRecovered(List<Double> recovered) { this.recovered = recovered; }
}
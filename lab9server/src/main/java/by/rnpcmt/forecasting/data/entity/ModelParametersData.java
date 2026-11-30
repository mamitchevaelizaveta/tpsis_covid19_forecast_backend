package by.rnpcmt.forecasting.data.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.Map;

@Entity
@Table(name = "model_parameters")
public class ModelParametersData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private ForecastModelData model;

    // Использование JSONB в PostgreSQL для хранения гибких параметров
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parameters_json", columnDefinition = "jsonb")
    private Map<String, Double> parameters;

    @Column(name = "target_indicator")
    private String targetIndicator;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ForecastModelData getModel() {
        return model;
    }

    public void setModel(ForecastModelData model) {
        this.model = model;
    }

    public Map<String, Double> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, Double> parameters) {
        this.parameters = parameters;
    }

    public String getTargetIndicator() {
        return targetIndicator;
    }

    public void setTargetIndicator(String targetIndicator) {
        this.targetIndicator = targetIndicator;
    }
}
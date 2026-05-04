package com.skydelay.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "predictions", indexes = {
        @Index(name = "idx_predictions_flight", columnList = "flight_id,created_at")
})
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id")
    private Flight flight;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "model_version_id")
    private ModelVersion modelVersion;

    /** Probabilidad de retraso ≥ 15 min, en [0,1]. */
    @Column(nullable = false)
    private double probability;

    /**
     * JSON con la lista de contribuciones por feature, ordenadas por valor
     * absoluto. Esquema:
     * {@code [{"feature":"wind_gust_ms","value":12.3,"weight":0.21,"contribution":2.58}, ...]}
     */
    @Lob
    @Column(name = "explanation_json", nullable = false, columnDefinition = "TEXT")
    private String explanationJson;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public Flight getFlight() { return flight; }
    public ModelVersion getModelVersion() { return modelVersion; }
    public double getProbability() { return probability; }
    public String getExplanationJson() { return explanationJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void setId(Long id) { this.id = id; }
    public void setFlight(Flight flight) { this.flight = flight; }
    public void setModelVersion(ModelVersion v) { this.modelVersion = v; }
    public void setProbability(double p) { this.probability = p; }
    public void setExplanationJson(String j) { this.explanationJson = j; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }
}

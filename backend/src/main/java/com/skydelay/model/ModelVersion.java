package com.skydelay.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Cada vez que se reentrena el modelo se inserta una fila aquí.
 * {@code weightsJson} es un array de {@code n+1} doubles (sesgo en el índice 0)
 * y {@code featureNamesJson} es un array de strings con los nombres en el
 * mismo orden que los pesos (sin contar el sesgo).
 */
@Entity
@Table(name = "model_versions")
public class ModelVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int version;

    @Column(name = "trained_at", nullable = false)
    private LocalDateTime trainedAt = LocalDateTime.now();

    @Column(name = "training_samples", nullable = false)
    private int trainingSamples;

    @Column(nullable = false)
    private double accuracy;

    @Column(nullable = false)
    private double auc;

    @Column(name = "brier_score", nullable = false)
    private double brierScore;

    @Lob
    @Column(name = "weights_json", nullable = false, columnDefinition = "LONGTEXT")
    private String weightsJson;

    @Lob
    @Column(name = "feature_names_json", nullable = false, columnDefinition = "TEXT")
    private String featureNamesJson;

    @Column(nullable = false)
    private boolean active = false;

    public Long getId() { return id; }
    public int getVersion() { return version; }
    public LocalDateTime getTrainedAt() { return trainedAt; }
    public int getTrainingSamples() { return trainingSamples; }
    public double getAccuracy() { return accuracy; }
    public double getAuc() { return auc; }
    public double getBrierScore() { return brierScore; }
    public String getWeightsJson() { return weightsJson; }
    public String getFeatureNamesJson() { return featureNamesJson; }
    public boolean isActive() { return active; }

    public void setId(Long id) { this.id = id; }
    public void setVersion(int version) { this.version = version; }
    public void setTrainedAt(LocalDateTime v) { this.trainedAt = v; }
    public void setTrainingSamples(int v) { this.trainingSamples = v; }
    public void setAccuracy(double v) { this.accuracy = v; }
    public void setAuc(double v) { this.auc = v; }
    public void setBrierScore(double v) { this.brierScore = v; }
    public void setWeightsJson(String v) { this.weightsJson = v; }
    public void setFeatureNamesJson(String v) { this.featureNamesJson = v; }
    public void setActive(boolean v) { this.active = v; }
}

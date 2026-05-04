package com.skydelay.ml;

import java.util.List;

/**
 * Modelo de regresión logística entrenado.
 *
 * <pre>
 *   weights[0]      → término de sesgo (b)
 *   weights[1..n]   → coeficientes para cada feature, en el orden de featureNames
 *
 *   logit(p) = b + Σ w_i · x_i
 *   p        = 1 / (1 + e^(-logit))
 * </pre>
 *
 * Para entrenar de forma estable hace falta normalizar las features con su
 * media y desviación estándar, así que el modelo guarda también esos parámetros
 * (mean[i], std[i]) y los aplica al hacer predicción.
 */
public final class LogisticRegressionModel {

    private final List<String> featureNames;
    private final double[] weights;     // length = n + 1 (sesgo en 0)
    private final double[] mean;        // length = n
    private final double[] std;         // length = n

    public LogisticRegressionModel(List<String> featureNames, double[] weights,
                                   double[] mean, double[] std) {
        if (weights.length != featureNames.size() + 1) {
            throw new IllegalArgumentException("weights debe tener size n+1");
        }
        if (mean.length != featureNames.size() || std.length != featureNames.size()) {
            throw new IllegalArgumentException("mean/std deben tener tamaño n");
        }
        this.featureNames = List.copyOf(featureNames);
        this.weights = weights.clone();
        this.mean = mean.clone();
        this.std = std.clone();
    }

    public List<String> featureNames() { return featureNames; }
    public double[] weights() { return weights.clone(); }
    public double[] mean() { return mean.clone(); }
    public double[] std() { return std.clone(); }

    /** Probabilidad p(y=1 | x). */
    public double predictProbability(double[] x) {
        double z = weights[0];
        for (int i = 0; i < x.length; i++) {
            double xn = (x[i] - mean[i]) / safeStd(std[i]);
            z += weights[i + 1] * xn;
        }
        return sigmoid(z);
    }

    /**
     * Contribución por feature al logit, en el espacio normalizado.
     * Se devuelve {@code [contribución_i ...]} (no incluye el sesgo).
     * Es lo que pinta el panel "¿Por qué?" del frontend.
     */
    public double[] contributions(double[] x) {
        double[] c = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            double xn = (x[i] - mean[i]) / safeStd(std[i]);
            c[i] = weights[i + 1] * xn;
        }
        return c;
    }

    public static double sigmoid(double z) {
        if (z >= 0) {
            double e = Math.exp(-z);
            return 1.0 / (1.0 + e);
        } else {
            double e = Math.exp(z);
            return e / (1.0 + e);
        }
    }

    private static double safeStd(double s) {
        return s < 1e-9 ? 1.0 : s;
    }
}

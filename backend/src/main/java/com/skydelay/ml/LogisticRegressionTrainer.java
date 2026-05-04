package com.skydelay.ml;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * Entrenador de regresión logística binaria por gradiente descendente
 * con regularización L2.
 *
 * <p>Función objetivo (negativa log-verosimilitud + L2):
 * <pre>
 *   J(w) = - 1/m * Σ [ y·log p + (1-y)·log(1-p) ]   +  λ/2 * ||w_{1..n}||²
 * </pre>
 *
 * El sesgo no se regulariza. Las features se estandarizan (z-score) antes
 * de entrenar para acelerar la convergencia y permitir un único learning rate.
 *
 * Es deliberadamente sencillo y autocontenido para que en la memoria se pueda
 * explicar cada línea: estandarización, sigmoide, gradiente, actualización
 * y métricas.
 */
@Component
public class LogisticRegressionTrainer {

    public static class Config {
        public int epochs = 400;
        public double learningRate = 0.05;
        public double l2 = 0.01;
    }

    public LogisticRegressionModel train(List<String> featureNames,
                                         double[][] X, int[] y,
                                         Config cfg) {
        return train(featureNames, X, y, cfg, null);
    }

    /**
     * Igual que {@link #train(List, double[][], int[], Config)} pero permite
     * pasar un callback que recibe el número de epoch terminado, útil para
     * emitir progreso al frontend.
     */
    public LogisticRegressionModel train(List<String> featureNames,
                                         double[][] X, int[] y,
                                         Config cfg,
                                         IntConsumer onEpochDone) {

        int m = X.length;
        if (m == 0) throw new IllegalArgumentException("dataset vacío");
        int n = X[0].length;

        // 1) Estandarización (mean / std por columna)
        double[] mean = new double[n];
        double[] std  = new double[n];
        for (double[] row : X) {
            for (int j = 0; j < n; j++) mean[j] += row[j];
        }
        for (int j = 0; j < n; j++) mean[j] /= m;
        for (double[] row : X) {
            for (int j = 0; j < n; j++) {
                double d = row[j] - mean[j];
                std[j] += d * d;
            }
        }
        for (int j = 0; j < n; j++) std[j] = Math.sqrt(std[j] / m);

        double[][] Xn = new double[m][n];
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                double s = std[j] < 1e-9 ? 1.0 : std[j];
                Xn[i][j] = (X[i][j] - mean[j]) / s;
            }
        }

        // 2) Inicialización
        double[] w = new double[n + 1];        // 0: sesgo
        double lr = cfg.learningRate;

        // 3) Gradiente descendente batch
        for (int epoch = 0; epoch < cfg.epochs; epoch++) {
            double[] grad = new double[n + 1];
            for (int i = 0; i < m; i++) {
                double z = w[0];
                double[] xi = Xn[i];
                for (int j = 0; j < n; j++) z += w[j + 1] * xi[j];
                double p = LogisticRegressionModel.sigmoid(z);
                double err = p - y[i];

                grad[0] += err;
                for (int j = 0; j < n; j++) grad[j + 1] += err * xi[j];
            }

            // Promedio + L2 (no se regulariza el sesgo)
            grad[0] /= m;
            for (int j = 0; j < n; j++) grad[j + 1] = grad[j + 1] / m + cfg.l2 * w[j + 1];

            // Actualización
            for (int k = 0; k < w.length; k++) w[k] -= lr * grad[k];

            if (onEpochDone != null) onEpochDone.accept(epoch + 1);
        }

        return new LogisticRegressionModel(featureNames, w, mean, std);
    }
}

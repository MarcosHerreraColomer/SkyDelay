package com.skydelay.ml;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test sanity-check del entrenador. Genera un dataset linealmente separable
 * (con un poco de ruido) y comprueba que el modelo aprende a clasificarlo.
 */
class LogisticRegressionTrainerTest {

    @Test
    void aprendeUnDatasetSeparable() {
        Random rng = new Random(7);
        int m = 600;
        double[][] X = new double[m][2];
        int[] y = new int[m];

        // Datos: y = 1 si x0 + x1 > 0 (con un poco de ruido)
        for (int i = 0; i < m; i++) {
            X[i][0] = rng.nextGaussian();
            X[i][1] = rng.nextGaussian();
            double z = X[i][0] + X[i][1] + rng.nextGaussian() * 0.2;
            y[i] = z > 0 ? 1 : 0;
        }

        LogisticRegressionTrainer trainer = new LogisticRegressionTrainer();
        LogisticRegressionTrainer.Config cfg = new LogisticRegressionTrainer.Config();
        cfg.epochs = 600;
        cfg.learningRate = 0.1;
        cfg.l2 = 0.0;

        LogisticRegressionModel model = trainer.train(List.of("x0", "x1"), X, y, cfg);

        double[] probs = new double[m];
        for (int i = 0; i < m; i++) probs[i] = model.predictProbability(X[i]);

        Metrics.Result r = Metrics.compute(probs, y);
        assertTrue(r.accuracy() > 0.92, "accuracy debería ser > 0.92, fue " + r.accuracy());
        assertTrue(r.auc()      > 0.97, "AUC debería ser > 0.97, fue " + r.auc());
    }

    @Test
    void contribucionesSumanAlLogit() {
        // Dataset trivial para tener un modelo
        Random rng = new Random(1);
        double[][] X = new double[200][3];
        int[] y = new int[200];
        for (int i = 0; i < 200; i++) {
            for (int j = 0; j < 3; j++) X[i][j] = rng.nextGaussian();
            y[i] = X[i][0] - X[i][2] > 0 ? 1 : 0;
        }
        LogisticRegressionModel model = new LogisticRegressionTrainer()
                .train(List.of("a", "b", "c"), X, y, new LogisticRegressionTrainer.Config());

        double[] x = X[0];
        double[] contribs = model.contributions(x);
        double sum = model.weights()[0];
        for (double c : contribs) sum += c;
        double p = LogisticRegressionModel.sigmoid(sum);
        assertEquals(p, model.predictProbability(x), 1e-9);
    }
}

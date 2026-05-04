package com.skydelay.ml;

import java.util.Arrays;
import java.util.Comparator;

/** Métricas binarias: accuracy con umbral 0.5, AUC-ROC y Brier score. */
public final class Metrics {

    private Metrics() { }

    public record Result(double accuracy, double auc, double brier) { }

    public static Result compute(double[] probs, int[] y) {
        if (probs.length != y.length) {
            throw new IllegalArgumentException("probs y y deben tener la misma longitud");
        }
        return new Result(accuracy(probs, y), auc(probs, y), brier(probs, y));
    }

    public static double accuracy(double[] probs, int[] y) {
        int ok = 0;
        for (int i = 0; i < y.length; i++) {
            int pred = probs[i] >= 0.5 ? 1 : 0;
            if (pred == y[i]) ok++;
        }
        return (double) ok / y.length;
    }

    public static double brier(double[] probs, int[] y) {
        double s = 0;
        for (int i = 0; i < y.length; i++) {
            double d = probs[i] - y[i];
            s += d * d;
        }
        return s / y.length;
    }

    /**
     * AUC-ROC por el método de Mann–Whitney U: cuenta pares (positivo, negativo)
     * donde el positivo tiene mayor score, resolviendo empates con 0.5.
     */
    public static double auc(double[] probs, int[] y) {
        int n = y.length;
        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        Arrays.sort(idx, Comparator.comparingDouble(i -> probs[i]));

        long pos = 0;
        for (int yi : y) if (yi == 1) pos++;
        long neg = n - pos;
        if (pos == 0 || neg == 0) return 0.5;

        // Suma de rangos de los positivos (rango = posición + 1, con empates promediados)
        double rankSumPos = 0;
        int i = 0;
        while (i < n) {
            int j = i;
            while (j < n && probs[idx[j]] == probs[idx[i]]) j++;
            double avgRank = (i + 1 + j) / 2.0;        // rango medio del bloque
            for (int k = i; k < j; k++) {
                if (y[idx[k]] == 1) rankSumPos += avgRank;
            }
            i = j;
        }

        double u = rankSumPos - pos * (pos + 1) / 2.0;
        return u / ((double) pos * neg);
    }
}

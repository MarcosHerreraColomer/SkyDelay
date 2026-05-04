package com.skydelay.ml;

import java.util.List;

/**
 * Vector de features de un vuelo, junto con los nombres en el mismo orden.
 * Inmutable para que el modelo siempre vea features bien alineadas con sus pesos.
 */
public record FeatureVector(List<String> names, double[] values) {

    public FeatureVector {
        if (names.size() != values.length) {
            throw new IllegalArgumentException(
                    "names (" + names.size() + ") y values (" + values.length + ") no coinciden");
        }
    }

    public int size() {
        return values.length;
    }
}

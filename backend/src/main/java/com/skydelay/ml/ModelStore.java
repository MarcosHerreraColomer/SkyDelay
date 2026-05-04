package com.skydelay.ml;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skydelay.model.ModelVersion;
import com.skydelay.repository.ModelVersionRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Gestor del modelo activo. Lee la última versión activa de la BD, la
 * deserializa y la cachea en memoria para que las predicciones online sean
 * rápidas y no toquen MySQL en cada llamada.
 *
 * Se invalida tras un re-entrenamiento (TrainingService llama a {@link #refresh()}).
 */
@Component
public class ModelStore {

    private final ModelVersionRepository repository;
    private final ObjectMapper json = new ObjectMapper();
    private final AtomicReference<Active> active = new AtomicReference<>();

    public record Active(ModelVersion version, LogisticRegressionModel model) { }

    public ModelStore(ModelVersionRepository repository) {
        this.repository = repository;
    }

    /** Devuelve el modelo activo, recargándolo de BD si hace falta. */
    public Optional<Active> getActive() {
        Active cached = active.get();
        if (cached != null) return Optional.of(cached);
        return refresh();
    }

    /** Fuerza una recarga desde BD. */
    public Optional<Active> refresh() {
        Optional<ModelVersion> opt = repository.findFirstByActiveTrue();
        if (opt.isEmpty()) {
            active.set(null);
            return Optional.empty();
        }
        ModelVersion v = opt.get();
        try {
            List<String> names = json.readValue(v.getFeatureNamesJson(), new TypeReference<>() { });
            Map<String, Object> w = json.readValue(v.getWeightsJson(), new TypeReference<>() { });
            double[] weights = toArray((List<Number>) w.get("weights"));
            double[] mean = toArray((List<Number>) w.get("mean"));
            double[] std = toArray((List<Number>) w.get("std"));
            LogisticRegressionModel model = new LogisticRegressionModel(names, weights, mean, std);
            Active a = new Active(v, model);
            active.set(a);
            return Optional.of(a);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo deserializar el modelo activo", e);
        }
    }

    /** Serializa pesos+mean+std como JSON único. */
    public String weightsToJson(LogisticRegressionModel model) {
        try {
            return json.writeValueAsString(Map.of(
                    "weights", model.weights(),
                    "mean", model.mean(),
                    "std", model.std()
            ));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo serializar pesos", e);
        }
    }

    public String featureNamesToJson(List<String> names) {
        try {
            return json.writeValueAsString(names);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo serializar featureNames", e);
        }
    }

    private static double[] toArray(List<Number> list) {
        double[] out = new double[list.size()];
        for (int i = 0; i < list.size(); i++) out[i] = list.get(i).doubleValue();
        return out;
    }
}

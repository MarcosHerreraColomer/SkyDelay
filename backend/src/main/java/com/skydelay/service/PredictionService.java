package com.skydelay.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skydelay.config.SkyDelayProperties;
import com.skydelay.dto.FlightDetailDto;
import com.skydelay.dto.FlightDto;
import com.skydelay.dto.PredictionDto;
import com.skydelay.ml.FeatureExtractor;
import com.skydelay.ml.FeatureVector;
import com.skydelay.ml.LogisticRegressionModel;
import com.skydelay.ml.ModelStore;
import com.skydelay.model.Flight;
import com.skydelay.model.ModelVersion;
import com.skydelay.model.Prediction;
import com.skydelay.repository.FlightRepository;
import com.skydelay.repository.PredictionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Calcula la predicción de retraso de un vuelo. Si hay una predicción reciente
 * (menos de {@code skydelay.prediction-cache-minutes} minutos) y producida por
 * la misma versión del modelo, se reutiliza.
 */
@Service
public class PredictionService {

    private final FeatureExtractor extractor;
    private final ModelStore modelStore;
    private final PredictionRepository predictions;
    private final FlightRepository flights;
    private final SkyDelayProperties props;
    private final ObjectMapper json = new ObjectMapper();

    public PredictionService(FeatureExtractor extractor,
                             ModelStore modelStore,
                             PredictionRepository predictions,
                             FlightRepository flights,
                             SkyDelayProperties props) {
        this.extractor = extractor;
        this.modelStore = modelStore;
        this.predictions = predictions;
        this.flights = flights;
        this.props = props;
    }

    /** Carga el vuelo (con sus relaciones) y, si hay modelo activo, calcula la predicción. */
    @Transactional
    public Optional<FlightDetailDto> getFlightDetail(Long id) {
        Optional<Flight> opt = flights.findById(id);
        if (opt.isEmpty()) return Optional.empty();
        Flight f = opt.get();
        // Forzamos la carga de las relaciones usadas en el DTO mientras estamos en transacción
        f.getAirline().getName();
        f.getOrigin().getIata();
        f.getDestination().getIata();
        Optional<PredictionDto> pred = predict(f);
        return Optional.of(new FlightDetailDto(FlightDto.from(f), pred.orElse(null)));
    }

    @Transactional
    public Optional<PredictionDto> predict(Flight flight) {
        Optional<ModelStore.Active> activeOpt = modelStore.getActive();
        if (activeOpt.isEmpty()) return Optional.empty();
        ModelStore.Active active = activeOpt.get();

        // ¿Cache válida?
        Optional<Prediction> cached = predictions.findLatestByFlightId(flight.getId());
        if (cached.isPresent() && isFresh(cached.get(), active.version())) {
            return Optional.of(toDto(cached.get(), active.version()));
        }

        FeatureVector fv = extractor.extract(flight);
        LogisticRegressionModel model = active.model();
        double p = model.predictProbability(fv.values());
        double[] contribs = model.contributions(fv.values());

        // Empaquetar contribuciones ordenadas por |c|
        List<PredictionDto.Contribution> list = new ArrayList<>();
        double[] weights = model.weights();
        for (int i = 0; i < fv.size(); i++) {
            list.add(new PredictionDto.Contribution(
                    fv.names().get(i), fv.values()[i], weights[i + 1], contribs[i]));
        }
        list.sort(Comparator.comparingDouble((PredictionDto.Contribution c) -> -Math.abs(c.contribution())));

        // Persistir
        Prediction entity = new Prediction();
        entity.setFlight(flight);
        entity.setModelVersion(active.version());
        entity.setProbability(p);
        entity.setExplanationJson(serialize(list));
        entity.setCreatedAt(LocalDateTime.now());
        predictions.save(entity);

        return Optional.of(new PredictionDto(p, riskLabel(p), list,
                active.version().getVersion(), entity.getCreatedAt()));
    }

    private boolean isFresh(Prediction p, ModelVersion currentVersion) {
        if (!p.getModelVersion().getId().equals(currentVersion.getId())) return false;
        return p.getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(props.getPredictionCacheMinutes()));
    }

    private PredictionDto toDto(Prediction p, ModelVersion v) {
        try {
            List<PredictionDto.Contribution> list = json.readValue(
                    p.getExplanationJson(), new TypeReference<>() { });
            return new PredictionDto(p.getProbability(), riskLabel(p.getProbability()),
                    list, v.getVersion(), p.getCreatedAt());
        } catch (Exception e) {
            throw new IllegalStateException("explanation_json corrupta para predicción " + p.getId(), e);
        }
    }

    private String serialize(List<PredictionDto.Contribution> list) {
        try { return json.writeValueAsString(list); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    private String riskLabel(double p) {
        if (p < 0.25) return "low";
        if (p < 0.55) return "medium";
        return "high";
    }
}

package com.skydelay.service;

import com.skydelay.dto.TrainingProgressDto;
import com.skydelay.dto.TrainingResultDto;
import com.skydelay.ml.*;
import com.skydelay.model.Flight;
import com.skydelay.model.ModelVersion;
import com.skydelay.repository.FlightRepository;
import com.skydelay.repository.ModelVersionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lee todo el histórico, extrae features y entrena una nueva
 * {@link ModelVersion}. Lo hace en segundo plano y va alimentando el
 * {@link TrainingProgressTracker} para que el frontend pueda pintar la barra.
 */
@Service
public class TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private final FlightRepository flights;
    private final ModelVersionRepository versions;
    private final FeatureExtractor extractor;
    private final LogisticRegressionTrainer trainer;
    private final ModelStore modelStore;
    private final TrainingProgressTracker tracker;
    private final TransactionTemplate tx;

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "skydelay-trainer");
        t.setDaemon(true);
        return t;
    });

    public TrainingService(FlightRepository flights,
                           ModelVersionRepository versions,
                           FeatureExtractor extractor,
                           LogisticRegressionTrainer trainer,
                           ModelStore modelStore,
                           TrainingProgressTracker tracker,
                           PlatformTransactionManager txManager) {
        this.flights = flights;
        this.versions = versions;
        this.extractor = extractor;
        this.trainer = trainer;
        this.modelStore = modelStore;
        this.tracker = tracker;
        this.tx = new TransactionTemplate(txManager);
    }

    /**
     * Lanza el entrenamiento en segundo plano si no hay otro en curso.
     * Devuelve siempre el progreso actual.
     */
    public synchronized TrainingProgressDto startTraining() {
        if (tracker.isRunning()) return tracker.get();
        tracker.start();
        executor.submit(this::runTrainingSafely);
        return tracker.get();
    }

    public TrainingProgressDto getProgress() {
        return tracker.get();
    }

    private void runTrainingSafely() {
        try {
            TrainingResultDto result = runTraining();
            tracker.completed(result);
        } catch (Exception e) {
            log.error("Entrenamiento falló", e);
            tracker.error(e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        }
    }

    /**
     * Ejecuta el entrenamiento completo. Toda la parte de BD se hace dentro de
     * transacciones acotadas, no envolvemos el método entero porque sería
     * demasiado larga (incluye los epochs).
     */
    private TrainingResultDto runTraining() {
        // 1) Cargar histórico (necesita transacción para que las relaciones
        //    LAZY estén accesibles cuando luego extraigamos features).
        tracker.update(0.02, "loading", "Cargando vuelos históricos");

        // Hacemos toda la fase pesada (carga + extracción de features) en una
        // única transacción para que las relaciones LAZY estén disponibles.
        return tx.execute(status -> {
            List<Flight> historical = flights.findAllHistorical();
            if (historical.size() < 50) {
                throw new IllegalStateException("Se necesitan al menos 50 vuelos históricos para entrenar (hay " + historical.size() + ")");
            }

            Collections.shuffle(historical, new Random(42));
            int splitIdx = (int) (historical.size() * 0.8);
            List<Flight> train = historical.subList(0, splitIdx);
            List<Flight> test  = historical.subList(splitIdx, historical.size());

            // 2) Features de entrenamiento
            List<String> names = extractor.featureNames();
            double[][] X = new double[train.size()][];
            int[] y = new int[train.size()];
            for (int i = 0; i < train.size(); i++) {
                FeatureVector fv = extractor.extract(train.get(i));
                X[i] = fv.values();
                y[i] = train.get(i).isDelayed() ? 1 : 0;
                if ((i & 63) == 0 || i == train.size() - 1) {
                    double frac = 0.05 + 0.25 * (i + 1.0) / train.size();
                    tracker.update(frac, "features-train",
                            "Extrayendo features (" + (i + 1) + "/" + train.size() + ")");
                }
            }

            // 3) Entrenamiento (epochs)
            LogisticRegressionTrainer.Config cfg = new LogisticRegressionTrainer.Config();
            int totalEpochs = cfg.epochs;
            LogisticRegressionModel model = trainer.train(names, X, y, cfg, epoch -> {
                if (epoch % 5 == 0 || epoch == totalEpochs) {
                    double frac = 0.30 + 0.50 * epoch / totalEpochs;
                    tracker.update(frac, "training", "Epoch " + epoch + "/" + totalEpochs);
                }
            });

            // 4) Features y métricas de test
            tracker.update(0.82, "features-test", "Evaluando en conjunto de test");
            double[] probs = new double[test.size()];
            int[] yTest = new int[test.size()];
            for (int i = 0; i < test.size(); i++) {
                FeatureVector fv = extractor.extract(test.get(i));
                probs[i] = model.predictProbability(fv.values());
                yTest[i] = test.get(i).isDelayed() ? 1 : 0;
            }
            tracker.update(0.92, "metrics", "Calculando métricas");
            Metrics.Result m = Metrics.compute(probs, yTest);

            // 5) Persistir y activar
            tracker.update(0.96, "saving", "Guardando modelo");
            versions.deactivateAll();
            ModelVersion mv = new ModelVersion();
            mv.setVersion(versions.findMaxVersion() + 1);
            mv.setTrainedAt(LocalDateTime.now());
            mv.setTrainingSamples(train.size());
            mv.setAccuracy(m.accuracy());
            mv.setAuc(m.auc());
            mv.setBrierScore(m.brier());
            mv.setWeightsJson(modelStore.weightsToJson(model));
            mv.setFeatureNamesJson(modelStore.featureNamesToJson(names));
            mv.setActive(true);
            versions.save(mv);
            modelStore.refresh();

            return new TrainingResultDto(mv.getId(), mv.getVersion(), mv.getTrainingSamples(),
                    mv.getAccuracy(), mv.getAuc(), mv.getBrierScore(), mv.isActive(), mv.getTrainedAt());
        });
    }

    @Transactional(readOnly = true)
    public List<TrainingResultDto> listVersions() {
        return versions.findAllByOrderByVersionDesc().stream().map(v -> new TrainingResultDto(
                v.getId(), v.getVersion(), v.getTrainingSamples(),
                v.getAccuracy(), v.getAuc(), v.getBrierScore(), v.isActive(), v.getTrainedAt()
        )).toList();
    }

    @Transactional
    public void activate(Long id) {
        versions.deactivateAll();
        versions.activate(id);
        modelStore.refresh();
    }
}

package com.skydelay.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Propiedades configurables desde {@code application.yml} bajo el prefijo
 * {@code skydelay}.
 */
@Configuration
@ConfigurationProperties(prefix = "skydelay")
public class SkyDelayProperties {

    private String adminKey = "change-me-please";
    private int predictionCacheMinutes = 30;
    private Cors cors = new Cors();
    private Seed seed = new Seed();
    private ExternalApis externalApis = new ExternalApis();

    public String getAdminKey() { return adminKey; }
    public void setAdminKey(String adminKey) { this.adminKey = adminKey; }

    public int getPredictionCacheMinutes() { return predictionCacheMinutes; }
    public void setPredictionCacheMinutes(int v) { this.predictionCacheMinutes = v; }

    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }

    public Seed getSeed() { return seed; }
    public void setSeed(Seed seed) { this.seed = seed; }

    public ExternalApis getExternalApis() { return externalApis; }
    public void setExternalApis(ExternalApis externalApis) { this.externalApis = externalApis; }

    // -------------------------------------------------------------------------

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:4200");
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> v) { this.allowedOrigins = v; }
    }

    public static class Seed {
        private boolean enabled = true;
        private int flights = 5000;
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getFlights() { return flights; }
        public void setFlights(int flights) { this.flights = flights; }
    }

    /**
     * Configuración de APIs externas de vuelos y meteorología.
     */
    public static class ExternalApis {
        private AviationStack aviationStack = new AviationStack();
        private Metar metar = new Metar();

        public AviationStack getAviationStack() { return aviationStack; }
        public void setAviationStack(AviationStack v) { this.aviationStack = v; }

        public Metar getMetar() { return metar; }
        public void setMetar(Metar v) { this.metar = v; }

        public static class AviationStack {
            /** API key obtenida en https://aviationstack.com */
            private String accessKey = "";
            /** URL base de AviationStack (http para free tier, https para planes de pago) */
            private String baseUrl = "http://api.aviationstack.com/v1";
            /** Límite de resultados por llamada */
            private int limit = 100;

            public String getAccessKey() { return accessKey; }
            public void setAccessKey(String v) { this.accessKey = v; }

            public String getBaseUrl() { return baseUrl; }
            public void setBaseUrl(String v) { this.baseUrl = v; }

            public int getLimit() { return limit; }
            public void setLimit(int v) { this.limit = v; }
        }

        public static class Metar {
            /** URL base de aviationweather.gov (API pública, sin key) */
            private String baseUrl = "https://aviationweather.gov/api/data";
            /** Horas hacia atrás para buscar el METAR más reciente */
            private int hoursBack = 2;

            public String getBaseUrl() { return baseUrl; }
            public void setBaseUrl(String v) { this.baseUrl = v; }

            public int getHoursBack() { return hoursBack; }
            public void setHoursBack(int v) { this.hoursBack = v; }
        }
    }
}

package com.skydelay.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtro muy ligero que protege todo lo que cuelga de {@code /api/admin/**}
 * exigiendo el header {@code X-Admin-Key} con el valor de
 * {@code skydelay.admin-key}. Es deliberadamente sencillo para no arrastrar
 * Spring Security en un TFG donde no aporta.
 */
@Configuration
public class AdminAuthFilter {

    @Bean
    public FilterRegistrationBean<OncePerRequestFilter> adminKeyFilter(SkyDelayProperties props) {
        FilterRegistrationBean<OncePerRequestFilter> bean = new FilterRegistrationBean<>();
        bean.setFilter(new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req,
                                            HttpServletResponse res,
                                            FilterChain chain) throws ServletException, IOException {
                // Dejamos pasar el preflight CORS sin pedir la admin key, para que
                // Spring le pueda añadir las cabeceras Access-Control-Allow-* y el
                // navegador permita la llamada real que sí trae el header.
                if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
                    chain.doFilter(req, res);
                    return;
                }
                String path = req.getRequestURI();
                if (path.startsWith("/api/admin/")) {
                    String key = req.getHeader("X-Admin-Key");
                    if (key == null || !key.equals(props.getAdminKey())) {
                        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        res.setContentType("application/json");
                        res.getWriter().write("{\"error\":\"missing or invalid X-Admin-Key\"}");
                        return;
                    }
                }
                chain.doFilter(req, res);
            }
        });
        bean.addUrlPatterns("/api/admin/*");
        return bean;
    }
}

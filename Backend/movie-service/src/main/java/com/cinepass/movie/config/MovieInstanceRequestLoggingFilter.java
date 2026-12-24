package com.cinepass.movie.config;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Logs which Movie Service process receives each request without changing API payloads. */
@Component
public class MovieInstanceRequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(MovieInstanceRequestLoggingFilter.class);

    @Value("${server.port:8082}")
    private String serverPort;

    @Value("${eureka.instance.instance-id:movie-service-${server.port:8082}}")
    private String instanceId;


    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        log.info("Request handled by Movie Service on port: {} | instance: {} | {} {}",
                serverPort, instanceId, request.getMethod(), request.getRequestURI());
        chain.doFilter(request, response);
    }
}

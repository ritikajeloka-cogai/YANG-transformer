/*
Copyright Verizon Inc. 
Licensed under the terms of the Apache License 2.0 license.  See LICENSE file in project root for terms.
*/
package com.vzw.yang.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

/**
 * Requires an API key in the X-API-Key header on every request.
 * Only the transform and validate endpoints accept the client key; every other
 * path (mapping management, Swagger, unknown paths) requires the admin key.
 * If no key is configured for a path the request is refused.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-API-Key";

    static final Set<String> CLIENT_PATHS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "/yangApiService/jsonToYangJson",
            "/yangApiService/validate")));

    private static final Logger logger = LogManager.getLogger(ApiKeyAuthFilter.class);

    private final byte[] clientKeyHash;
    private final byte[] adminKeyHash;
    private final UrlPathHelper pathHelper = new UrlPathHelper();

    public ApiKeyAuthFilter(@Value("${yang.security.api-key:}") String clientKey,
                            @Value("${yang.security.admin-key:}") String adminKey) {
        this.clientKeyHash = hashKey(clientKey);
        this.adminKeyHash = hashKey(adminKey);
        if (adminKeyHash == null) {
            logger.error("ApiKeyAuthFilter: yang.security.admin-key is not set; management endpoints are disabled");
        }
        if (clientKeyHash == null) {
            logger.error("ApiKeyAuthFilter: yang.security.api-key is not set; only the admin key can call transform endpoints");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (CorsUtils.isPreFlightRequest(request)) {
            chain.doFilter(request, response);
            return;
        }

        boolean clientPath = CLIENT_PATHS.contains(pathHelper.getPathWithinApplication(request));
        if (adminKeyHash == null && (!clientPath || clientKeyHash == null)) {
            reject(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "API authentication is not configured");
            return;
        }

        byte[] presented = hashKey(request.getHeader(API_KEY_HEADER));
        if (presented == null) {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid API key");
            return;
        }

        boolean isAdmin = matches(adminKeyHash, presented);
        boolean isClient = matches(clientKeyHash, presented);
        if (isAdmin || (clientPath && isClient)) {
            chain.doFilter(request, response);
        } else if (isClient) {
            reject(response, HttpServletResponse.SC_FORBIDDEN, "Admin API key required");
        } else {
            reject(response, HttpServletResponse.SC_UNAUTHORIZED, "Missing or invalid API key");
        }
    }

    private static boolean matches(byte[] expected, byte[] presented) {
        return expected != null && MessageDigest.isEqual(expected, presented);
    }

    private static byte[] hashKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            return null;
        }
        try {
            return MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void reject(HttpServletResponse response, int status, String message) throws IOException {
        JSONObject body = new JSONObject();
        body.put("message", message);
        body.put("success", false);
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.getWriter().write(body.toString());
    }
}

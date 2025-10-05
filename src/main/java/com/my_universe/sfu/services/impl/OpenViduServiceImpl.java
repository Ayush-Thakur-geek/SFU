package com.my_universe.sfu.services.impl;

import com.my_universe.sfu.services.OpenViduService;
import io.openvidu.java.client.*;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class OpenViduServiceImpl implements OpenViduService {

    @Value("${open-vidu.url}")
    private String url;

    @Value("${open-vidu.secret}")
    private String secret;

    private final RestTemplate restTemplate;

    public OpenViduServiceImpl() {
        this.restTemplate = new RestTemplate();
    }

    @PostConstruct
    public void init() {
        // Add basic auth interceptor
        restTemplate.getInterceptors().add((request, body, execution) -> {
            String auth = "OPENVIDUAPP:" + secret;
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes());
            request.getHeaders().add("Authorization", "Basic " + new String(encodedAuth));
            request.getHeaders().add("Content-Type", "application/json");
            return execution.execute(request, body);
        });
    }

    @Override
    public String createSession() {
        String endpoint = url + "/openvidu/api/sessions";

        Map<String, Object> body = new HashMap<>();
        body.put("customSessionId", "session_" + UUID.randomUUID().toString());

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    endpoint,
                    body,
                    Map.class
            );
            return (String) response.getBody().get("sessionId");
        } catch (Exception e) {
            throw new RuntimeException("Failed to create session: " + e.getMessage());
        }
    }

    @Override
    public String createConnection(String sessionId, ConnectionProperties connectionProperties) {
        String endpoint = url + "/openvidu/api/sessions/" + sessionId + "/connection";

        Map<String, Object> body = new HashMap<>();
        // Add connection properties if needed

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    endpoint,
                    body,
                    Map.class
            );
            return (String) response.getBody().get("token");
        } catch (Exception e) {
            throw new RuntimeException("Failed to create connection: " + e.getMessage());
        }
    }

    @Override
    public String createConnection(String sessionId) {
        return createConnection(sessionId, null);
    }
}
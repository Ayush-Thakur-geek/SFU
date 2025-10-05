package com.my_universe.sfu.controllers;

import com.google.gson.Gson;
import com.my_universe.sfu.dtos.TokenRequestDto;
import io.livekit.server.AccessToken;
import io.livekit.server.RoomJoin;
import io.livekit.server.RoomName;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
public class RtcController {

    @Value("${openvidu.url:http://localhost:7880}")
    private String openviduUrl;

    @Value("${openvidu.secret:secret}")
    private String openviduSecret;

    private final RestTemplate restTemplate;

    public RtcController() {
        this.restTemplate = new RestTemplate();
    }

    @PostConstruct
    public void init() {
        // Add basic auth
        restTemplate.getInterceptors().add((request, body, execution) -> {
            String auth = "OPENVIDUAPP:" + openviduSecret;
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes());
            request.getHeaders().add("Authorization", "Basic " + new String(encodedAuth));
            request.getHeaders().add("Content-Type", "application/json");
            return execution.execute(request, body);
        });
    }

    @PostMapping(value = "/token")
    public ResponseEntity<Map<String, String>> createToken(@RequestBody TokenRequestDto tokenRequestDto) {
        String roomName = tokenRequestDto.getRoomName();
        String participantName = tokenRequestDto.getName();

        if (roomName == null || participantName == null) {
            return ResponseEntity.badRequest().body(Map.of("errorMessage", "roomName and participantName are required"));
        }

        AccessToken token = new AccessToken("devkey", "secret");
        token.setName(participantName);
        token.setIdentity(participantName);
        token.addGrants(new RoomJoin(true), new RoomName(roomName));

        return ResponseEntity.ok(Map.of(
                "token", token.toJwt(),
                "sessionId", roomName
        ));
    }

    private String createOrGetSession(String customSessionId) {
        String endpoint = openviduUrl + "/openvidu/api/sessions";

        Map<String, Object> body = new HashMap<>();
        body.put("customSessionId", customSessionId);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(endpoint, body, Map.class);
            return (String) response.getBody().get("sessionId");
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                // Session already exists, return it
                return customSessionId;
            }
            throw new RuntimeException("Failed to create session: " + e.getMessage());
        }
    }

    private String createConnection(String sessionId, String participantName) {
        String endpoint = openviduUrl + "/openvidu/api/sessions/" + sessionId + "/connection";

        Map<String, Object> body = new HashMap<>();
        Map<String, Object> connectionData = new HashMap<>();
        connectionData.put("userId", participantName);
        body.put("data", new Gson().toJson(connectionData));

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(endpoint, body, Map.class);
            return (String) response.getBody().get("token");
        } catch (Exception e) {
            throw new RuntimeException("Failed to create connection: " + e.getMessage());
        }
    }
}

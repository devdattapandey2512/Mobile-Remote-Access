package com.example.mdm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.SecureRandom;
import java.util.Base64;

@RestController
public class SignalingController {

    @Autowired
    private SshRegistryService sshRegistryService;

    @Autowired
    private MqttGateway mqttGateway;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${ssh.host}")
    private String sshHost;

    private final SecureRandom random = new SecureRandom();

    @PostMapping("/api/remote/start/{deviceId}")
    public ResponseEntity<Void> startRemoteSession(@PathVariable String deviceId) {
        String vncPassword = generateVncPassword();
        int remotePort = sshRegistryService.registerSession(deviceId, vncPassword);

        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("action", "START_SESSION");
        payload.put("ssh_host", sshHost);
        payload.put("remote_port", remotePort);
        payload.put("vnc_pw", vncPassword);

        try {
            String payloadString = objectMapper.writeValueAsString(payload);
            mqttGateway.sendToMqtt(payloadString, "cmnd/device/" + deviceId);
        } catch (Exception e) {
            // Handle JSON processing exception
            return ResponseEntity.internalServerError().build();
        }

        return ResponseEntity.ok().build();
    }

    private String generateVncPassword() {
        byte[] bytes = new byte[6];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

package com.example.mdm;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class SshRegistryService {

    private static final int BASE_PORT = 15000;
    private static final String SESSION_KEY_PREFIX = "remote_support:session:";
    private static final String PORT_COUNTER_KEY = "remote_support:port_counter";

    @Autowired
    private StringRedisTemplate redisTemplate;

    public int registerSession(String deviceId, String vncPassword) {
        Long portOffset = redisTemplate.opsForValue().increment(PORT_COUNTER_KEY);
        int port = BASE_PORT + portOffset.intValue();
        String key = SESSION_KEY_PREFIX + deviceId;

        Map<String, String> sessionInfo = new HashMap<>();
        sessionInfo.put("port", String.valueOf(port));
        sessionInfo.put("vncPassword", vncPassword);

        redisTemplate.opsForHash().putAll(key, sessionInfo);
        redisTemplate.expire(key, 1, TimeUnit.HOURS); // TTL of 1 hour
        return port;
    }

    public void releaseSession(String deviceId) {
        String key = SESSION_KEY_PREFIX + deviceId;
        redisTemplate.delete(key);
    }

    public Map<Object, Object> getSessionInfo(String deviceId) {
        String key = SESSION_KEY_PREFIX + deviceId;
        return redisTemplate.opsForHash().entries(key);
    }
}

package com.example.mdm;

import org.eclipse.paho.mqttv5.client.IMqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.mqtt.core.ClientManager;
import org.springframework.integration.mqtt.core.Mqttv5ClientManager;
import org.springframework.integration.mqtt.inbound.Mqttv5PahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.outbound.Mqttv5PahoMessageHandler;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.beans.factory.annotation.Autowired;
import com.example.mdm.SshRegistryService;
import org.springframework.beans.factory.annotation.Value;


@Configuration
public class MqttConfig {

    @Autowired
    private SshRegistryService sshRegistryService;

    @Value("${mqtt.broker.url}")
    private String mqttUrl;
    private static final String CLIENT_ID = "spring-boot-3-client";
    private static final String TOPIC = "error/device/#";

    // 1. Connection Options (Paho v5)
    @Bean
    public MqttConnectionOptions mqttConnectionOptions() {
        MqttConnectionOptions options = new MqttConnectionOptions();
        options.setServerURIs(new String[] { mqttUrl });
        options.setCleanStart(true);
        options.setAutomaticReconnect(true);
        return options;
    }

    @Bean
    public ClientManager<IMqttAsyncClient, MqttConnectionOptions> clientManager() {
        return new Mqttv5ClientManager(mqttConnectionOptions(), CLIENT_ID);
    }

    // 2. Outbound Handler (Publishing)
    @Bean
    public MessageChannel mqttOutboundChannel() {
        return new DirectChannel();
    }

    @Bean
    public IntegrationFlow mqttOutboundFlow() {
        return IntegrationFlow.from(mqttOutboundChannel())
                .handle(mqttOutbound())
                .get();
    }

    public MessageHandler mqttOutbound() {
        Mqttv5PahoMessageHandler messageHandler = new Mqttv5PahoMessageHandler(clientManager());
        return messageHandler;
    }

    // 3. Inbound Flow (Subscribing)
    @Bean
    public IntegrationFlow mqttInboundFlow() {
        Mqttv5PahoMessageDrivenChannelAdapter adapter =
                new Mqttv5PahoMessageDrivenChannelAdapter(clientManager(), TOPIC);

        return IntegrationFlow.from(adapter)
                .handle(message -> {
                    String topic = (String) message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC);
                    if (topic != null && topic.startsWith("error/device/")) {
                        String deviceId = topic.substring("error/device/".length());
                        if ("ERROR".equals(message.getPayload())) {
                            sshRegistryService.releaseSession(deviceId);
                        }
                    }
                })
                .get();
    }
}

import 'dart:async';
import 'dart:convert';
import 'dart:ui';
import 'package:flutter/material.dart';
import 'package:flutter_background_service/flutter_background_service.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:mobile_app/services/mqtt_service.dart';
import 'package:mobile_app/services/vnc_service.dart';
import 'package:mobile_app/services/ssh_service.dart';

Future<void> initializeService() async {
  final service = FlutterBackgroundService();

  await service.configure(
    androidConfiguration: AndroidConfiguration(
      onStart: onStart,
      isForegroundMode: true,
      autoStart: true,
    ),
    iosConfiguration: IosConfiguration(
      onForeground: onStart,
      onBackground: onIosBackground,
    ),
  );
  service.startService();
}

@pragma('vm:entry-point')
Future<bool> onIosBackground(ServiceInstance service) async {
  WidgetsFlutterBinding.ensureInitialized();
  DartPluginRegistrant.ensureInitialized();
  return true;
}

@pragma('vm:entry-point')
void onStart(ServiceInstance service) async {
  DartPluginRegistrant.ensureInitialized();
  const storage = FlutterSecureStorage();

  // Load configuration from secure storage
  final mqttBroker = await storage.read(key: 'mqtt_broker');
  final deviceId = await storage.read(key: 'device_id');
  final sshPassword = await storage.read(key: 'ssh_password');
  final apiKey = await storage.read(key: 'api_key');

  if (mqttBroker == null || deviceId == null) {
    service.stopSelf();
    return;
  }

  final MqttService mqttService = MqttService(server: mqttBroker, clientIdentifier: 'flutter_client');
  final VncService vncService = VncService();
  final SshService sshService = SshService();

  // Connect to MQTT and subscribe to the command topic
  mqttService.connect();
  mqttService.client.onConnected = () {
    mqttService.subscribe('device/$deviceId/command');
    service.invoke('update', {'mqtt_status': 'Connected'});
  };

  // Listen for incoming MQTT messages
  mqttService.client.updates?.listen((List<MqttReceivedMessage<MqttMessage>> c) {
    final MqttPublishMessage recMess = c[0].payload as MqttPublishMessage;
    final String payload = MqttPublishPayload.bytesToStringAsString(recMess.payload.message);
    final command = jsonDecode(payload);

    if (command['action'] == 'START_VNC') {
      final String sshHost = command['ssh_host'];
      final int sshPort = command['ssh_port'];
      final String sshUser = command['ssh_user'];
      final int remoteForwardPort = command['remote_forward_port'];
      final String vncPassword = command['vnc_password'];

      if (apiKey == null || sshPassword == null) {
        return;
      }

      // Start VNC and SSH tunnel in parallel
      vncService.startVncServer(vncPassword, apiKey);
      sshService.startTunnel(
        host: sshHost,
        port: sshPort,
        username: sshUser,
        password: sshPassword,
        remotePort: remoteForwardPort,
      );

      service.invoke('update', {'session_info': 'Active - Port: $remoteForwardPort'});
    }
  });

  service.on('stopService').listen((event) {
    vncService.stopVncServer();
    sshService.stopTunnel();
    mqttService.disconnect();
    service.stopSelf();
    service.invoke('update', {'mqtt_status': 'Disconnected', 'session_info': 'No active session'});
  });
}

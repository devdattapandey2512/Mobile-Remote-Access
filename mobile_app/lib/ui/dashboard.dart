import 'package:flutter/material.dart';
import 'package:flutter_background_service/flutter_background_service.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:device_info_plus/device_info_plus.dart';
import 'package:permission_handler/permission_handler.dart';

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({Key? key}) : super(key: key);

  @override
  _DashboardScreenState createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  String _mqttStatus = 'Disconnected';
  String _sessionInfo = 'No active session';
  final _storage = const FlutterSecureStorage();
  final _mqttBrokerController = TextEditingController();
  final _sshPasswordController = TextEditingController();
  final _apiKeyController = TextEditingController();

  @override
  void initState() {
    super.initState();
    _requestPermissions();
    FlutterBackgroundService().on('update').listen((data) {
      setState(() {
        _mqttStatus = data?['mqtt_status'] ?? _mqttStatus;
        _sessionInfo = data?['session_info'] ?? _sessionInfo;
      });
    });
  }

  void _requestPermissions() async {
    if (await Permission.systemAlertWindow.isDenied) {
      await Permission.systemAlertWindow.request();
    }
    if (await Permission.notification.isDenied) {
      await Permission.notification.request();
    }
    if (await Permission.ignoreBatteryOptimizations.isDenied) {
      await Permission.ignoreBatteryOptimizations.request();
    }
  }

  void _saveSettings() async {
    final deviceInfo = DeviceInfoPlugin();
    final androidInfo = await deviceInfo.androidInfo;
    final deviceId = androidInfo.id;

    await _storage.write(key: 'mqtt_broker', value: _mqttBrokerController.text);
    await _storage.write(key: 'ssh_password', value: _sshPasswordController.text);
    await _storage.write(key: 'api_key', value: _apiKeyController.text);
    await _storage.write(key: 'device_id', value: deviceId);

    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(content: Text('Settings saved!')),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Remote Support Dashboard'),
      ),
      body: Padding(
        padding: const EdgeInsets.all(16.0),
        child: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'MQTT Status: $_mqttStatus',
                style: const TextStyle(fontSize: 18),
              ),
              const SizedBox(height: 16),
              Text(
                'Session Info: $_sessionInfo',
                style: const TextStyle(fontSize: 18),
              ),
              const SizedBox(height: 16),
              TextField(
                controller: _mqttBrokerController,
                decoration: const InputDecoration(
                  labelText: 'MQTT Broker Address',
                ),
              ),
              const SizedBox(height: 16),
              TextField(
                controller: _sshPasswordController,
                obscureText: true,
                decoration: const InputDecoration(
                  labelText: 'SSH Password',
                ),
              ),
              const SizedBox(height: 16),
              TextField(
                controller: _apiKeyController,
                decoration: const InputDecoration(
                  labelText: 'droidVNC-NG API Key',
                ),
              ),
              const SizedBox(height: 32),
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                children: [
                  ElevatedButton(
                    onPressed: _saveSettings,
                    child: const Text('Save Settings'),
                  ),
                  ElevatedButton(
                    onPressed: () {
                      FlutterBackgroundService().invoke('stopService');
                    },
                    child: const Text('Terminate Session'),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}

import 'package:android_intent_plus/android_intent.dart';

class VncService {
  Future<void> startVncServer(String password, String apiKey) async {
    final intent = AndroidIntent(
      action: 'net.christianbeier.droidvnc_ng.ACTION_START',
      package: 'net.christianbeier.droidvnc_ng',
      componentName: 'net.christianbeier.droidvnc_ng.MainService',
      arguments: {
        'EXTRA_PASSWORD': password,
        'EXTRA_PORT': 5900,
        'EXTRA_ACCESS_KEY': apiKey,
      },
    );
    await intent.launch();
  }

  Future<void> stopVncServer() async {
    final intent = AndroidIntent(
      action: 'net.christianbeier.droidvnc_ng.ACTION_STOP',
      package: 'net.christianbeier.droidvnc_ng',
      componentName: 'net.christianbeier.droidvnc_ng.MainService',
    );
    await intent.launch();
  }
}

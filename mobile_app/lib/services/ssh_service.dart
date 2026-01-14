import 'dart:io';
import 'package:dartssh2/dartssh2.dart';

class SshService {
  late SSHClient _client;

  Future<void> startTunnel({
    required String host,
    required int port,
    required String username,
    required String password,
    required int remotePort,
  }) async {
    try {
      _client = SSHClient(
        await SSHSocket.connect(host, port),
        username: username,
        onPasswordRequest: () => password,
      );

      final forwarded = await _client.forwardRemote(port: remotePort);

      if (forwarded == null) {
        print('Failed to forward remote port');
        return;
      }

      await for (final connection in forwarded) {
        final socket = await Socket.connect('localhost', 5900);
        connection.stream.cast<List<int>>().pipe(socket);
        socket.pipe(connection.sink);
      }
    } catch (e) {
      print('SSH connection failed: $e');
    }
  }

  void stopTunnel() {
    _client.close();
  }
}

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

void main() => runApp(const MyApp());

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Caller Announcer',
      theme: ThemeData.dark(),
      home: const CallerAnnouncerScreen(),
    );
  }
}

class CallerAnnouncerScreen extends StatefulWidget {
  const CallerAnnouncerScreen({super.key});

  @override
  State<CallerAnnouncerScreen> createState() => _CallerAnnouncerScreenState();
}

class _CallerAnnouncerScreenState extends State<CallerAnnouncerScreen> {
  static const platform = MethodChannel('caller_announcer');

  String _status = 'Initializing...';
  bool _isRunning = false;
  bool _hasPermissions = false;
  String _lastCaller = 'None';

  @override
  void initState() {
    super.initState();
    _initializeApp();
  }

  Future<void> _initializeApp() async {
    try {
      // Check if TTS is ready
      final bool isTtsReady = await platform.invokeMethod('checkTTS');

      setState(() {
        _isRunning = isTtsReady;
        _hasPermissions = isTtsReady;
        _status =
            isTtsReady
                ? 'Caller Announcer is running...\nAll incoming calls will be announced in Amharic'
                : 'Initializing TTS...';
      });

      if (!isTtsReady) {
        // Wait a bit and check again
        await Future.delayed(const Duration(seconds: 2));
        _initializeApp();
      }
    } on PlatformException catch (e) {
      setState(() {
        _status = 'Error: ${e.message}';
        _isRunning = false;
      });
    }
  }

  Future<void> _testAnnouncement() async {
    try {
      await platform.invokeMethod('announceCaller', {
        'number': '+251911223344',
      });
      setState(() {
        _lastCaller = '+251911223344 (Test)';
      });
    } on PlatformException catch (e) {
      ScaffoldMessenger.of(
        context,
      ).showSnackBar(SnackBar(content: Text('Test failed: ${e.message}')));
    }
  }

  Future<void> _checkPermissions() async {
    try {
      final bool isReady = await platform.invokeMethod('checkTTS');
      setState(() {
        _hasPermissions = isReady;
        _isRunning = isReady;
        _status =
            isReady
                ? 'All permissions granted!\nCaller Announcer is active.'
                : 'Waiting for permissions...\nPlease grant all requested permissions.';
      });
    } on PlatformException catch (e) {
      setState(() {
        _status = 'Error checking permissions: ${e.message}';
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Colors.black,
      appBar: AppBar(
        title: const Text(
          'Caller Announcer',
          style: TextStyle(color: Colors.white, fontWeight: FontWeight.bold),
        ),
        backgroundColor: Colors.green[900],
        elevation: 0,
        centerTitle: true,
      ),
      body: Padding(
        padding: const EdgeInsets.all(20.0),
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            // Status Icon
            Icon(
              _isRunning ? Icons.phone_callback : Icons.phone_disabled,
              size: 80,
              color: _isRunning ? Colors.green : Colors.orange,
            ),

            const SizedBox(height: 30),

            // Status Text
            Text(
              _status,
              style: const TextStyle(
                color: Colors.white,
                fontSize: 18,
                height: 1.5,
              ),
              textAlign: TextAlign.center,
            ),

            const SizedBox(height: 40),

            // Status Cards
            Row(
              children: [
                Expanded(
                  child: _buildStatusCard(
                    'Service Status',
                    _isRunning ? 'Active' : 'Inactive',
                    _isRunning ? Colors.green : Colors.orange,
                    _isRunning ? Icons.check_circle : Icons.error,
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: _buildStatusCard(
                    'Permissions',
                    _hasPermissions ? 'Granted' : 'Required',
                    _hasPermissions ? Colors.green : Colors.orange,
                    _hasPermissions ? Icons.lock_open : Icons.lock,
                  ),
                ),
              ],
            ),

            const SizedBox(height: 20),

            // Last Caller Card
            Card(
              color: Colors.grey[900],
              child: Padding(
                padding: const EdgeInsets.all(16.0),
                child: Column(
                  children: [
                    const Row(
                      children: [
                        Icon(Icons.history, color: Colors.white70),
                        SizedBox(width: 8),
                        Text(
                          'Last Caller',
                          style: TextStyle(color: Colors.white70, fontSize: 16),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    Text(
                      _lastCaller,
                      style: const TextStyle(
                        color: Colors.white,
                        fontSize: 18,
                        fontWeight: FontWeight.bold,
                      ),
                    ),
                  ],
                ),
              ),
            ),

            const SizedBox(height: 30),

            // Buttons
            Row(
              children: [
                Expanded(
                  child: ElevatedButton.icon(
                    icon: const Icon(Icons.volume_up),
                    label: const Text('Test Announcement'),
                    onPressed: _testAnnouncement,
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.blue[800],
                      padding: const EdgeInsets.symmetric(vertical: 15),
                    ),
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: ElevatedButton.icon(
                    icon: const Icon(Icons.refresh),
                    label: const Text('Check Status'),
                    onPressed: _checkPermissions,
                    style: ElevatedButton.styleFrom(
                      backgroundColor: Colors.green[800],
                      padding: const EdgeInsets.symmetric(vertical: 15),
                    ),
                  ),
                ),
              ],
            ),

            const SizedBox(height: 20),

            // Information
            const Card(
              color: Colors.blueGrey,
              child: Padding(
                padding: EdgeInsets.all(16.0),
                child: Column(
                  children: [
                    Row(
                      children: [
                        Icon(Icons.info, color: Colors.white70),
                        SizedBox(width: 8),
                        Text(
                          'How it works:',
                          style: TextStyle(
                            color: Colors.white,
                            fontWeight: FontWeight.bold,
                          ),
                        ),
                      ],
                    ),
                    SizedBox(height: 8),
                    Text(
                      '• Announce calls in Amharic\n'
                      '• Speaks contact names if saved\n'
                      '• Reads numbers digit by digit\n'
                      '• Works in background',
                      style: TextStyle(color: Colors.white70),
                    ),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildStatusCard(
    String title,
    String status,
    Color color,
    IconData icon,
  ) {
    return Card(
      color: Colors.grey[900],
      child: Padding(
        padding: const EdgeInsets.all(12.0),
        child: Column(
          children: [
            Icon(icon, color: color, size: 30),
            const SizedBox(height: 8),
            Text(
              title,
              style: const TextStyle(color: Colors.white70, fontSize: 12),
            ),
            Text(
              status,
              style: TextStyle(
                color: color,
                fontSize: 14,
                fontWeight: FontWeight.bold,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

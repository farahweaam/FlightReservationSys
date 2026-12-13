
import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'dart:async';

import 'dart:convert';

void main() {
  runApp(const FlyMateApp());
}

// FlyMate color palette
class FlyMateColors {
  static const Color ocean = Color(0xFF102A43);
  static const Color sky = Color(0xFFD9F0FF);
  static const Color teal = Color(0xFF2A9D8F);
  static const Color sand = Color(0xFFF4EBDD);
  static const Color coral = Color(0xFFF28C78);
  static const Color background = Color(0xFFF7FAFC);
  static const Color textSecondary = Color(0xFF647789);
}

class FlyMateApp extends StatelessWidget {
  const FlyMateApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      title: 'FlyMate',
      theme: ThemeData(
        useMaterial3: true,
        scaffoldBackgroundColor: FlyMateColors.background,
        colorScheme: ColorScheme.fromSeed(
          seedColor: FlyMateColors.teal,
          primary: FlyMateColors.ocean,
          secondary: FlyMateColors.teal,
        ),
        fontFamily: 'Roboto',
      ),
      home: const FlyMateHomePage(),
    );
  }
}

class FlyMateHomePage extends StatefulWidget {
  const FlyMateHomePage({super.key});


  @override
  State<FlyMateHomePage> createState() => _FlyMateHomePageState();
}

class _FlyMateHomePageState extends State<FlyMateHomePage> {
  static const MethodChannel _channel =
  MethodChannel('com.example.flightsystem/flymate');
  Timer? _countdownTimer;
  DateTime _currentTime = DateTime.now();

  List<dynamic> _upcomingFlights = [];
  bool _isLoading = true;
  String? _errorMessage;

  Duration _getRemainingTime() {
    final flight = Map<String, dynamic>.from(
      _upcomingFlights.first as Map,
    );

    final departureTime = (flight['departureTime'] as num).toInt();

    final departureDate = DateTime.fromMillisecondsSinceEpoch(
      departureTime,
    );

    final remaining = departureDate.difference(_currentTime);

    return remaining.isNegative ? Duration.zero : remaining;
  }

  @override
  void initState() {
    super.initState();
    _loadUpcomingFlights();

    _countdownTimer = Timer.periodic(
      const Duration(seconds: 1),
          (_) {
        if (mounted) {
          setState(() {
            _currentTime = DateTime.now();
          });
        }
      },
    );
  }

  @override
  void dispose() {
    _countdownTimer?.cancel();
    super.dispose();
  }

  // Retrieve upcoming reservations from the Kotlin application.
  Future<void> _loadUpcomingFlights() async {
    try {
      final List<dynamic> flights =
          await _channel.invokeListMethod<dynamic>('getUpcomingFlights') ??
              [];

      if (!mounted) return;

      setState(() {
        _upcomingFlights = flights;
        _isLoading = false;
        _errorMessage = null;
      });
    } on PlatformException catch (e) {
      if (!mounted) return;

      setState(() {
        _isLoading = false;
        _errorMessage = e.message ?? 'Could not load your flights.';
      });
    } on MissingPluginException {
      if (!mounted) return;

      setState(() {
        _isLoading = false;
        _errorMessage = 'FlyMate could not connect to the Android app.';
      });
    } catch (e) {
      if (!mounted) return;

      setState(() {
        _isLoading = false;
        _errorMessage = 'Could not connect to your reservations.';
      });
    }
  }



  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: CustomScrollView(
          slivers: [
            SliverToBoxAdapter(
              child: _buildHeader(context),
            ),
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(20, 24, 20, 0),
                child: _buildUpcomingFlight(context),
              ),
            ),
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(20, 30, 20, 16),
                child: _buildSectionTitle(),
              ),
            ),
            SliverPadding(
              padding: const EdgeInsets.symmetric(horizontal: 20),
              sliver: SliverGrid(
                delegate: SliverChildListDelegate([
                  _FeatureCard(
                    title: 'Flight Countdown',
                    subtitle: 'Count down to your next departure',
                    icon: Icons.flight_takeoff_rounded,
                    color: FlyMateColors.sky,
                    iconColor: FlyMateColors.ocean,
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => FlightCountdownScreen(
                            flights: _upcomingFlights,
                          ),
                        ),
                      );
                    },
                  ),
                  _FeatureCard(
                    title: 'Packing Checklist',
                    subtitle: 'Pack everything you need',
                    icon: Icons.luggage_rounded,
                    color: const Color(0xFFE1F3ED),
                    iconColor: FlyMateColors.teal,
                    onTap: () {
                      if (_upcomingFlights.isEmpty) {
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(
                            content: Text('You need an upcoming reservation first.'),
                          ),
                        );
                        return;
                      }

                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => PackingChecklistScreen(
                            reservationId: (
                                _upcomingFlights.first as Map
                            )['reservationId'] as int,
                            destination: (
                                _upcomingFlights.first as Map
                            )['destination']?.toString() ?? 'Your destination',
                          ),
                        ),
                      );
                    },
                  ),
                  _FeatureCard(
                    title: 'Travel Reminders',
                    subtitle: 'Stay ready before takeoff',
                    icon: Icons.notifications_active_rounded,
                    color: FlyMateColors.sand,
                    iconColor: const Color(0xFF9A7044),
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => ReminderPlannerScreen(
                            flights: _upcomingFlights,
                          ),
                        ),
                      );
                    },
                  ),
                  _FeatureCard(
                    title: 'Travel Journal',
                    subtitle: 'Save your travel memories',
                    icon: Icons.menu_book_rounded,
                    color: const Color(0xFFFCE7E2),
                    iconColor: const Color(0xFFC76D5C),
                    onTap: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => const TravelJournalScreen(),
                        ),
                      );
                    },
                  ),
                ]),
                gridDelegate:
                const SliverGridDelegateWithFixedCrossAxisCount(
                  crossAxisCount: 2,
                  crossAxisSpacing: 14,
                  mainAxisSpacing: 14,
                  childAspectRatio: 0.91,
                ),
              ),
            ),
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.fromLTRB(20, 30, 20, 24),
                child: _buildFooter(),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildHeader(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.fromLTRB(24, 22, 24, 28),
      decoration: const BoxDecoration(
        color: FlyMateColors.ocean,
        borderRadius: BorderRadius.only(
          bottomLeft: Radius.circular(30),
          bottomRight: Radius.circular(30),
        ),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 43,
                height: 43,
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.13),
                  borderRadius: BorderRadius.circular(14),
                ),
                child: const Icon(
                  Icons.flight_rounded,
                  color: Colors.white,
                  size: 25,
                ),
              ),
              const SizedBox(width: 11),
              const Text(
                'FlyMate',
                style: TextStyle(
                  color: Colors.white,
                  fontSize: 24,
                  fontWeight: FontWeight.bold,
                  letterSpacing: 0.4,
                ),
              ),
              const Spacer(),
              Container(
                padding: const EdgeInsets.symmetric(
                  horizontal: 12,
                  vertical: 8,
                ),
                decoration: BoxDecoration(
                  color: Colors.white.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(20),
                ),
                child: const Row(
                  children: [
                    Icon(
                      Icons.explore_rounded,
                      color: Color(0xFF8FE0D2),
                      size: 15,
                    ),
                    SizedBox(width: 5),
                    Text(
                      'Explore',
                      style: TextStyle(
                        color: Colors.white,
                        fontSize: 12,
                        fontWeight: FontWeight.w500,
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: 32),
          const Text(
            'READY FOR YOUR NEXT ADVENTURE?',
            style: TextStyle(
              color: Color(0xFF8FE0D2),
              fontSize: 11,
              fontWeight: FontWeight.bold,
              letterSpacing: 1.5,
            ),
          ),
          const SizedBox(height: 10),
          const Text(
            'Travel smarter.',
            style: TextStyle(
              color: Colors.white,
              fontSize: 29,
              height: 1.25,
              fontWeight: FontWeight.bold,
            ),
          ),
          const SizedBox(height: 10),
          const Text(
            'Everything you need before takeoff, '
                'all in one place.',
            style: TextStyle(
              color: Color(0xFFD9F0FF),
              fontSize: 14,
              height: 1.5,
            ),
          ),
        ],
      ),
    );
  }

  // Displays the nearest upcoming reservation.
  Widget _buildUpcomingFlight(BuildContext context) {
    if (_isLoading) {
      return Container(
        padding: const EdgeInsets.all(30),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(22),
        ),
        child: const Center(
          child: CircularProgressIndicator(
            color: FlyMateColors.teal,
          ),
        ),
      );
    }

    if (_errorMessage != null) {
      return Container(
        width: double.infinity,
        padding: const EdgeInsets.all(20),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(22),
        ),
        child: Column(
          children: [
            const Icon(
              Icons.error_outline,
              color: Colors.red,
              size: 32,
            ),
            const SizedBox(height: 10),
            Text(
              _errorMessage!,
              textAlign: TextAlign.center,
              style: const TextStyle(
                color: FlyMateColors.ocean,
              ),
            ),
            const SizedBox(height: 12),
            TextButton(
              onPressed: _loadUpcomingFlights,
              child: const Text('Try again'),
            ),
          ],
        ),
      );
    }

    if (_upcomingFlights.isEmpty) {
      return Container(
        width: double.infinity,
        padding: const EdgeInsets.all(20),
        decoration: BoxDecoration(
          color: Colors.white,
          borderRadius: BorderRadius.circular(22),
          border: Border.all(color: const Color(0xFFE7EEF3)),
        ),
        child: const Column(
          children: [
            Icon(
              Icons.airplanemode_active_rounded,
              color: FlyMateColors.ocean,
              size: 40,
            ),
            SizedBox(height: 13),
            Text(
              'No upcoming flights yet',
              style: TextStyle(
                color: FlyMateColors.ocean,
                fontSize: 17,
                fontWeight: FontWeight.bold,
              ),
            ),
            SizedBox(height: 6),
            Text(
              'Your next reservation will appear here.',
              textAlign: TextAlign.center,
              style: TextStyle(
                color: FlyMateColors.textSecondary,
                fontSize: 12,
              ),
            ),
          ],
        ),
      );
    }

    final flight =
    Map<String, dynamic>.from(_upcomingFlights.first as Map);

    final String destination =
        flight['destination']?.toString() ?? 'Unknown';

    final int departureTime =
    (flight['departureTime'] as num).toInt();

    final DateTime departure =
    DateTime.fromMillisecondsSinceEpoch(departureTime).toLocal();

    final String formattedDate =
        '${departure.day.toString().padLeft(2, '0')}/'
        '${departure.month.toString().padLeft(2, '0')}/'
        '${departure.year}';

    final int hour = departure.hour;

    final String formattedTime =
        '${(hour % 12 == 0 ? 12 : hour % 12).toString().padLeft(2, '0')}:'
        '${departure.minute.toString().padLeft(2, '0')} '
        '${hour >= 12 ? 'PM' : 'AM'}';

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: const Color(0xFFE7EEF3)),
        boxShadow: [
          BoxShadow(
            color: FlyMateColors.ocean.withValues(alpha: 0.04),
            blurRadius: 15,
            offset: const Offset(0, 5),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Row(
            children: [
              Icon(
                Icons.flight_rounded,
                color: FlyMateColors.teal,
                size: 19,
              ),
              SizedBox(width: 8),
              Text(
                'YOUR NEXT ADVENTURE',
                style: TextStyle(
                  color: FlyMateColors.textSecondary,
                  fontSize: 11,
                  fontWeight: FontWeight.bold,
                  letterSpacing: 1.1,
                ),
              ),
            ],
          ),
          const SizedBox(height: 20),
          Center(
            child: Column(
              children: [
                Container(
                  width: 62,
                  height: 62,
                  decoration: const BoxDecoration(
                    color: FlyMateColors.sky,
                    shape: BoxShape.circle,
                  ),
                  child: const Icon(
                    Icons.airplanemode_active_rounded,
                    color: FlyMateColors.ocean,
                    size: 30,
                  ),
                ),
                const SizedBox(height: 13),
                Text(
                  destination,
                  style: const TextStyle(
                    color: FlyMateColors.ocean,
                    fontSize: 21,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                const SizedBox(height: 6),
                const Text(
                  'Your next flight',
                  style: TextStyle(
                    color: FlyMateColors.textSecondary,
                    fontSize: 12,
                  ),
                ),
                const SizedBox(height: 15),
                Text(
                  formattedDate,
                  style: const TextStyle(
                    color: FlyMateColors.ocean,
                    fontSize: 16,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                const SizedBox(height: 4),
                Text(
                  formattedTime,
                  style: const TextStyle(
                    color: FlyMateColors.teal,
                    fontSize: 15,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                const SizedBox(height: 20),

                const Text(
                  'Time until departure',
                  style: TextStyle(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                    color: FlyMateColors.textSecondary,
                  ),
                ),

                const SizedBox(height: 12),

                Builder(
                  builder: (context) {
                    final remaining = _getRemainingTime();

                    final values = [
                      remaining.inDays.toString().padLeft(2, '0'),
                      (remaining.inHours % 24).toString().padLeft(2, '0'),
                      (remaining.inMinutes % 60).toString().padLeft(2, '0'),
                      (remaining.inSeconds % 60).toString().padLeft(2, '0'),
                    ];

                    const labels = ['DAYS', 'HOURS', 'MINUTES', 'SECONDS'];

                    return Row(
                      children: List.generate(4, (index) {
                        return Expanded(
                          child: Container(
                            margin: const EdgeInsets.symmetric(horizontal: 3),
                            padding: const EdgeInsets.symmetric(vertical: 12),
                            decoration: BoxDecoration(
                              color: FlyMateColors.sky,
                              borderRadius: BorderRadius.circular(12),
                            ),
                            child: Column(
                              children: [
                                Text(
                                  values[index],
                                  style: const TextStyle(
                                    fontSize: 22,
                                    fontWeight: FontWeight.bold,
                                    color: FlyMateColors.ocean,
                                  ),
                                ),
                                const SizedBox(height: 4),
                                Text(
                                  labels[index],
                                  style: const TextStyle(
                                    fontSize: 9,
                                    fontWeight: FontWeight.w600,
                                    color: FlyMateColors.textSecondary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        );
                      }),
                    );
                  },
                ),

                const SizedBox(height: 8),


                const SizedBox(height: 12),
                Text(
                  'Reservation #${flight['reservationId']}',
                  style: const TextStyle(
                    color: FlyMateColors.textSecondary,
                    fontSize: 12,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildSectionTitle() {
    return const Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Your travel toolkit',
          style: TextStyle(
            color: FlyMateColors.ocean,
            fontSize: 21,
            fontWeight: FontWeight.bold,
          ),
        ),
        SizedBox(height: 5),
        Text(
          'Make every journey easier.',
          style: TextStyle(
            color: FlyMateColors.textSecondary,
            fontSize: 13,
          ),
        ),
      ],
    );
  }

  Widget _buildFooter() {
    return const Center(
      child: Column(
        children: [
          Icon(
            Icons.flight_takeoff_rounded,
            color: FlyMateColors.teal,
            size: 22,
          ),
          SizedBox(height: 8),
          Text(
            'FLYMATE  ·  TRAVEL SMARTER',
            style: TextStyle(
              color: FlyMateColors.textSecondary,
              fontSize: 10,
              fontWeight: FontWeight.bold,
              letterSpacing: 1.5,
            ),
          ),
        ],
      ),
    );
  }
}

class _FeatureCard extends StatelessWidget {
  final String title;
  final String subtitle;
  final IconData icon;
  final Color color;
  final Color iconColor;
  final VoidCallback onTap;

  const _FeatureCard({
    required this.title,
    required this.subtitle,
    required this.icon,
    required this.color,
    required this.iconColor,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    return Material(
      color: Colors.white,
      borderRadius: BorderRadius.circular(20),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(20),
        child: Container(
          padding: const EdgeInsets.all(15),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(20),
            border: Border.all(
              color: const Color(0xFFE7EEF3),
            ),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Container(
                width: 45,
                height: 45,
                decoration: BoxDecoration(
                  color: color,
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Icon(
                  icon,
                  color: iconColor,
                  size: 24,
                ),
              ),
              const Spacer(),
              Text(
                title,
                style: const TextStyle(
                  color: FlyMateColors.ocean,
                  fontSize: 14,
                  fontWeight: FontWeight.bold,
                ),
              ),
              const SizedBox(height: 6),
              Text(
                subtitle,
                style: const TextStyle(
                  color: FlyMateColors.textSecondary,
                  fontSize: 11,
                  height: 1.4,
                ),
              ),
              const SizedBox(height: 8),
              Row(
                children: [
                  Text(
                    'Explore',
                    style: TextStyle(
                      color: iconColor,
                      fontSize: 11,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  const SizedBox(width: 4),
                  Icon(
                    Icons.arrow_forward_rounded,
                    color: iconColor,
                    size: 14,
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





class FlightCountdownScreen extends StatefulWidget {
  final List<dynamic> flights;

  const FlightCountdownScreen({
    super.key,
    required this.flights,
  });

  @override
  State<FlightCountdownScreen> createState() =>
      _FlightCountdownScreenState();
}



// countdown tap
class _FlightCountdownScreenState
    extends State<FlightCountdownScreen> {
  int _selectedFlightIndex = 0;
  DateTime _currentTime = DateTime.now();
  Timer? _timer;

  @override
  void initState() {
    super.initState();

    _timer = Timer.periodic(
      const Duration(seconds: 1),
          (_) {
        if (mounted) {
          setState(() {
            _currentTime = DateTime.now();
          });
        }
      },
    );
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Map<String, dynamic> get _selectedFlight {
    return Map<String, dynamic>.from(
      widget.flights[_selectedFlightIndex] as Map,
    );
  }

  Duration get _remainingTime {
    final departureTime =
    (_selectedFlight['departureTime'] as num).toInt();

    final departure = DateTime.fromMillisecondsSinceEpoch(
      departureTime,
    );

    final remaining = departure.difference(_currentTime);

    return remaining.isNegative ? Duration.zero : remaining;
  }

  String _formatDate(int timestamp) {
    final date = DateTime.fromMillisecondsSinceEpoch(timestamp);

    return '${date.day.toString().padLeft(2, '0')}/'
        '${date.month.toString().padLeft(2, '0')}/'
        '${date.year}';
  }

  String _formatTime(int timestamp) {
    final date = DateTime.fromMillisecondsSinceEpoch(timestamp);

    final hour = date.hour % 12 == 0 ? 12 : date.hour % 12;
    final minute = date.minute.toString().padLeft(2, '0');
    final period = date.hour >= 12 ? 'PM' : 'AM';

    return '$hour:$minute $period';
  }

  Widget _buildCountdownBox(String value, String label) {
    return Expanded(
      child: Container(
        margin: const EdgeInsets.symmetric(horizontal: 3),
        padding: const EdgeInsets.symmetric(vertical: 15),
        decoration: BoxDecoration(
          color: FlyMateColors.sky,
          borderRadius: BorderRadius.circular(14),
        ),
        child: Column(
          children: [
            Text(
              value,
              style: const TextStyle(
                color: FlyMateColors.ocean,
                fontSize: 25,
                fontWeight: FontWeight.bold,
              ),
            ),
            const SizedBox(height: 5),
            Text(
              label,
              style: const TextStyle(
                color: FlyMateColors.textSecondary,
                fontSize: 9,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    if (widget.flights.isEmpty) {
      return Scaffold(
        backgroundColor: FlyMateColors.background,
        appBar: AppBar(
          title: const Text('Flight Countdown'),
          backgroundColor: FlyMateColors.background,
        ),
        body: const Center(
          child: Text('No upcoming flights found.'),
        ),
      );
    }

    final flight = _selectedFlight;
    final destination = flight['destination']?.toString() ?? 'Unknown';
    final departureTime =
    (flight['departureTime'] as num).toInt();

    final remaining = _remainingTime;

    final days = remaining.inDays.toString().padLeft(2, '0');
    final hours = (remaining.inHours % 24).toString().padLeft(2, '0');
    final minutes = (remaining.inMinutes % 60).toString().padLeft(2, '0');
    final seconds = (remaining.inSeconds % 60).toString().padLeft(2, '0');

    return Scaffold(
      backgroundColor: FlyMateColors.background,
      appBar: AppBar(
        title: const Text(
          'Flight Countdown',
          style: TextStyle(
            color: FlyMateColors.ocean,
            fontWeight: FontWeight.bold,
          ),
        ),
        backgroundColor: FlyMateColors.background,
        elevation: 0,
        iconTheme: const IconThemeData(
          color: FlyMateColors.ocean,
        ),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              padding: const EdgeInsets.all(22),
              decoration: BoxDecoration(
                color: FlyMateColors.ocean,
                borderRadius: BorderRadius.circular(24),
              ),
              child: Column(
                children: [
                  const Icon(
                    Icons.flight_takeoff_rounded,
                    color: FlyMateColors.sky,
                    size: 42,
                  ),
                  const SizedBox(height: 16),
                  const Text(
                    'YOUR NEXT ADVENTURE AWAITS!',
                    textAlign: TextAlign.center,
                    style: TextStyle(
                      color: FlyMateColors.sky,
                      fontSize: 12,
                      fontWeight: FontWeight.w600,
                      letterSpacing: 1,
                    ),
                  ),
                  const SizedBox(height: 12),
                  Text(
                    destination,
                    textAlign: TextAlign.center,
                    style: const TextStyle(
                      color: Colors.white,
                      fontSize: 28,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  const SizedBox(height: 25),
                  const Text(
                    'TIME UNTIL DEPARTURE',
                    style: TextStyle(
                      color: FlyMateColors.sky,
                      fontSize: 12,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                  const SizedBox(height: 14),
                  Row(
                    children: [
                      _buildCountdownBox(days, 'DAYS'),
                      _buildCountdownBox(hours, 'HOURS'),
                      _buildCountdownBox(minutes, 'MINS'),
                      _buildCountdownBox(seconds, 'SECS'),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: 25),

            if (widget.flights.length > 1) ...[
              const Text(
                'Choose a flight',
                style: TextStyle(
                  color: FlyMateColors.ocean,
                  fontSize: 18,
                  fontWeight: FontWeight.bold,
                ),
              ),
              const SizedBox(height: 12),
              ...List.generate(widget.flights.length, (index) {
                final item = Map<String, dynamic>.from(
                  widget.flights[index] as Map,
                );

                final isSelected = index == _selectedFlightIndex;

                return GestureDetector(
                  onTap: () {
                    setState(() {
                      _selectedFlightIndex = index;
                    });
                  },
                  child: Container(
                    margin: const EdgeInsets.only(bottom: 10),
                    padding: const EdgeInsets.all(15),
                    decoration: BoxDecoration(
                      color: isSelected
                          ? FlyMateColors.sky
                          : Colors.white,
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(
                        color: isSelected
                            ? FlyMateColors.teal
                            : FlyMateColors.sky,
                        width: isSelected ? 2 : 1,
                      ),
                    ),
                    child: Row(
                      children: [
                        const Icon(
                          Icons.flight_rounded,
                          color: FlyMateColors.ocean,
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Text(
                                item['destination']?.toString() ?? 'Unknown',
                                style: const TextStyle(
                                  color: FlyMateColors.ocean,
                                  fontWeight: FontWeight.bold,
                                ),
                              ),
                              const SizedBox(height: 4),
                              Text(
                                _formatDate(
                                  (item['departureTime'] as num).toInt(),
                                ),
                                style: const TextStyle(
                                  color: FlyMateColors.textSecondary,
                                  fontSize: 12,
                                ),
                              ),
                            ],
                          ),
                        ),
                        if (isSelected)
                          const Icon(
                            Icons.check_circle,
                            color: FlyMateColors.teal,
                          ),
                      ],
                    ),
                  ),
                );
              }),
              const SizedBox(height: 15),
            ],

            const Text(
              'Flight details',
              style: TextStyle(
                color: FlyMateColors.ocean,
                fontSize: 20,
                fontWeight: FontWeight.bold,
              ),
            ),
            const SizedBox(height: 12),
            Container(
              padding: const EdgeInsets.all(18),
              decoration: BoxDecoration(
                color: Colors.white,
                borderRadius: BorderRadius.circular(18),
              ),
              child: Column(
                children: [
                  _detailRow('Destination', destination),
                  _detailRow(
                    'Departure date',
                    _formatDate(departureTime),
                  ),
                  _detailRow(
                    'Departure time',
                    _formatTime(departureTime),
                  ),
                  _detailRow(
                    'Reservation number',
                    '#${flight['reservationId']}',
                  ),
                  _detailRow(
                    'Seat number',
                    flight['seatNumber']?.toString() ?? 'Not assigned',
                  ),
                  _detailRow(
                    'Class',
                    flight['classType']?.toString() ?? 'Not available',
                  ),
                  _detailRow(
                    'Ticket price',
                    flight['price']?.toString() ?? 'Not available',
                    isLast: true,
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _detailRow(
      String label,
      String value, {
        bool isLast = false,
      }) {
    return Padding(
      padding: EdgeInsets.only(
        bottom: isLast ? 0 : 14,
      ),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Expanded(
            child: Text(
              label,
              style: const TextStyle(
                color: FlyMateColors.textSecondary,
                fontSize: 13,
              ),
            ),
          ),
          const SizedBox(width: 12),
          Flexible(
            child: Text(
              value,
              textAlign: TextAlign.end,
              style: const TextStyle(
                color: FlyMateColors.ocean,
                fontSize: 13,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
  }
}


//packing tap
class PackingItem {
  String id;
  String name;
  bool isPacked;

  PackingItem({
    required this.id,
    required this.name,
    this.isPacked = false,
  });

  Map<String, dynamic> toJson() => {
    'id': id,
    'name': name,
    'isPacked': isPacked,
  };

  factory PackingItem.fromJson(Map<String, dynamic> json) {
    return PackingItem(
      id: json['id'] as String,
      name: json['name'] as String,
      isPacked: json['isPacked'] as bool? ?? false,
    );
  }
}

class PackingCategory {
  String id;
  String name;
  List<PackingItem> items;

  PackingCategory({
    required this.id,
    required this.name,
    required this.items,
  });

  Map<String, dynamic> toJson() => {
    'id': id,
    'name': name,
    'items': items.map((item) => item.toJson()).toList(),
  };

  factory PackingCategory.fromJson(Map<String, dynamic> json) {
    return PackingCategory(
      id: json['id'] as String,
      name: json['name'] as String,
      items: (json['items'] as List<dynamic>)
          .map(
            (item) => PackingItem.fromJson(
          Map<String, dynamic>.from(item as Map),
        ),
      )
          .toList(),
    );
  }
}


//reminders

class TravelReminder {
  final int id;
  final int reservationId;
  String title;
  String description;
  int scheduledTime;

  TravelReminder({
    required this.id,
    required this.reservationId,
    required this.title,
    required this.description,
    required this.scheduledTime,
  });

  Map<String, dynamic> toJson() => {
    'id': id,
    'reservationId': reservationId,
    'title': title,
    'description': description,
    'scheduledTime': scheduledTime,
  };

  factory TravelReminder.fromJson(Map<String, dynamic> json) {
    return TravelReminder(
      id: json['id'] as int,
      reservationId: json['reservationId'] as int,
      title: json['title'] as String,
      description: json['description'] as String,
      scheduledTime: json['scheduledTime'] as int,
    );
  }
}


class ReminderStorage {
  static const MethodChannel _channel =
  MethodChannel('com.example.flightsystem/flymate');

  static Future<List<TravelReminder>> loadReminders() async {
    final String? savedJson =
    await _channel.invokeMethod<String>('loadReminders');

    if (savedJson == null || savedJson.isEmpty) {
      return [];
    }

    final List<dynamic> decoded = jsonDecode(savedJson);

    return decoded
        .map((item) => TravelReminder.fromJson(
      Map<String, dynamic>.from(item),
    ))
        .toList();
  }

  static Future<void> saveReminders(
      List<TravelReminder> reminders) async {
    final String encoded = jsonEncode(
      reminders.map((reminder) => reminder.toJson()).toList(),
    );

    await _channel.invokeMethod<void>(
      'saveReminders',
      {'reminders': encoded},
    );
  }
}

// storage manager


class PackingStorage {
  static const MethodChannel _channel =
  MethodChannel('com.example.flightsystem/flymate');

  static Future<List<PackingCategory>> loadChecklist(
      int reservationId,
      ) async {
    final String? savedData = await _channel.invokeMethod<String>(
      'loadPackingChecklist',
      {'reservationId': reservationId},
    );

    if (savedData == null) {
      return _createDefaultChecklist();
    }

    final decodedData = jsonDecode(savedData) as List<dynamic>;

    return decodedData
        .map(
          (category) => PackingCategory.fromJson(
        Map<String, dynamic>.from(category as Map),
      ),
    )
        .toList();
  }

  static Future<void> saveChecklist(
      int reservationId,
      List<PackingCategory> categories,
      ) async {
    final String data = jsonEncode(
      categories.map((category) => category.toJson()).toList(),
    );

    await _channel.invokeMethod<bool>(
      'savePackingChecklist',
      {
        'reservationId': reservationId,
        'data': data,
      },
    );
  }

  static List<PackingCategory> _createDefaultChecklist() {
    return [
      PackingCategory(
        id: 'documents',
        name: 'Documents',
        items: [
          PackingItem(id: 'passport', name: 'Passport'),
          PackingItem(id: 'tickets', name: 'Flight tickets'),
          PackingItem(id: 'insurance', name: 'Travel insurance'),
        ],
      ),
      PackingCategory(
        id: 'clothing',
        name: 'Clothing',
        items: [
          PackingItem(id: 'shirts', name: 'Shirts'),
          PackingItem(id: 'trousers', name: 'Trousers'),
          PackingItem(id: 'shoes', name: 'Comfortable shoes'),
          PackingItem(id: 'jacket', name: 'Jacket'),
        ],
      ),
      PackingCategory(
        id: 'electronics',
        name: 'Electronics',
        items: [
          PackingItem(id: 'charger', name: 'Phone charger'),
          PackingItem(id: 'headphones', name: 'Headphones'),
          PackingItem(id: 'powerbank', name: 'Power bank'),
        ],
      ),
      PackingCategory(
        id: 'toiletries',
        name: 'Toiletries',
        items: [
          PackingItem(id: 'toothbrush', name: 'Toothbrush'),
          PackingItem(id: 'toothpaste', name: 'Toothpaste'),
          PackingItem(id: 'skincare', name: 'Skincare products'),
        ],
      ),
    ];
  }
}




// Packing Checklist Screen
class PackingChecklistScreen extends StatefulWidget {
  final int reservationId;
  final String destination;

  const PackingChecklistScreen({
    super.key,
    required this.reservationId,
    required this.destination,
  });

  @override
  State<PackingChecklistScreen> createState() =>
      _PackingChecklistScreenState();
}

class _PackingChecklistScreenState
    extends State<PackingChecklistScreen> {
  List<PackingCategory> _categories = [];
  bool _isLoading = true;

  @override
  void initState() {
    super.initState();
    _loadChecklist();
  }

  Future<void> _loadChecklist() async {
    final categories = await PackingStorage.loadChecklist(
      widget.reservationId,
    );

    if (!mounted) return;

    setState(() {
      _categories = categories;
      _isLoading = false;
    });
  }

  Future<void> _saveChecklist() async {
    await PackingStorage.saveChecklist(
      widget.reservationId,
      _categories,
    );
  }

  int get _totalItems =>
      _categories.fold(0, (sum, category) => sum + category.items.length);

  int get _packedItems => _categories.fold(
    0,
        (sum, category) =>
    sum + category.items.where((item) => item.isPacked).length,
  );

  double get _progress =>
      _totalItems == 0 ? 0 : _packedItems / _totalItems;


  Future<void> _showEditDialog({
    required String title,
    required String initialValue,
    required String actionLabel,
    required ValueChanged<String> onSave,
  }) async {
    final controller = TextEditingController(text: initialValue);

    try {
      final result = await showDialog<String>(
        context: context,
        builder: (dialogContext) {
          return AlertDialog(
            title: Text(title),
            content: TextField(
              controller: controller,
              autofocus: true,
              maxLength: 40,
              decoration: const InputDecoration(
                hintText: 'Enter a name',
                border: OutlineInputBorder(),
              ),
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(dialogContext),
                child: const Text('Cancel'),
              ),
              ElevatedButton(
                onPressed: () {
                  final value = controller.text.trim();

                  if (value.isNotEmpty) {
                    Navigator.pop(dialogContext, value);
                  }
                },
                child: Text(actionLabel),
              ),
            ],
          );
        },
      );

      if (result != null && result.trim().isNotEmpty && mounted) {
        onSave(result.trim());
        await _saveChecklist();
      }
    } finally {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        controller.dispose();
      });
    }
  }


  Future<void> _confirmDelete({
    required String title,
    required String message,
    required VoidCallback onDelete,
  }) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (dialogContext) {
        return AlertDialog(
          title: Text(title),
          content: Text(message),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(dialogContext, false),
              child: const Text('Cancel'),
            ),
            TextButton(
              onPressed: () => Navigator.pop(dialogContext, true),
              child: const Text(
                'Delete',
                style: TextStyle(color: Colors.red),
              ),
            ),
          ],
        );
      },
    );

    if (confirmed == true) {
      onDelete();
      await _saveChecklist();

      if (mounted) {
        setState(() {});
      }
    }
  }

  Future<void> _addCategory() async {
    await _showEditDialog(
      title: 'New Category',
      initialValue: '',
      actionLabel: 'Add',
      onSave: (name) {
        setState(() {
          _categories.add(
            PackingCategory(
              id: DateTime.now().microsecondsSinceEpoch.toString(),
              name: name,
              items: [],
            ),
          );
        });
      },
    );
  }

  Future<void> _editCategory(int index) async {
    final category = _categories[index];

    await _showEditDialog(
      title: 'Edit Category',
      initialValue: category.name,
      actionLabel: 'Save',
      onSave: (name) {
        setState(() {
          category.name = name;
        });
      },
    );
  }

  Future<void> _deleteCategory(int index) async {
    await _confirmDelete(
      title: 'Delete Category?',
      message:
      'This will also delete all items inside this category.',
      onDelete: () {
        setState(() {
          _categories.removeAt(index);
        });
      },
    );
  }

  Future<void> _addItem(int categoryIndex) async {
    await _showEditDialog(
      title: 'Add Packing Item',
      initialValue: '',
      actionLabel: 'Add',
      onSave: (name) {
        setState(() {
          _categories[categoryIndex].items.add(
            PackingItem(
              id: DateTime.now().microsecondsSinceEpoch.toString(),
              name: name,
            ),
          );
        });
      },
    );
  }

  Future<void> _editItem(
      int categoryIndex,
      int itemIndex,
      ) async {
    final item = _categories[categoryIndex].items[itemIndex];

    await _showEditDialog(
      title: 'Edit Packing Item',
      initialValue: item.name,
      actionLabel: 'Save',
      onSave: (name) {
        setState(() {
          item.name = name;
        });
      },
    );
  }

  Future<void> _deleteItem(
      int categoryIndex,
      int itemIndex,
      ) async {
    await _confirmDelete(
      title: 'Delete Item?',
      message: 'Are you sure you want to remove this item?',
      onDelete: () {
        setState(() {
          _categories[categoryIndex].items.removeAt(itemIndex);
        });
      },
    );
  }

  Future<void> _toggleItem(
      int categoryIndex,
      int itemIndex,
      bool? checked,
      ) async {
    setState(() {
      _categories[categoryIndex].items[itemIndex].isPacked =
          checked ?? false;
    });

    await _saveChecklist();
  }

  Widget _buildCategory(int categoryIndex) {
    final category = _categories[categoryIndex];

    final packedCount =
        category.items.where((item) => item.isPacked).length;

    return Container(
      margin: const EdgeInsets.only(bottom: 14),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(18),
      ),
      child: ExpansionTile(
        initiallyExpanded: true,
        shape: const Border(),
        collapsedShape: const Border(),
        tilePadding: const EdgeInsets.symmetric(horizontal: 16),
        childrenPadding: const EdgeInsets.fromLTRB(12, 0, 12, 12),
        title: Text(
          category.name,
          style: const TextStyle(
            color: FlyMateColors.ocean,
            fontSize: 16,
            fontWeight: FontWeight.bold,
          ),
        ),
        subtitle: Text(
          '$packedCount / ${category.items.length} packed',
          style: const TextStyle(
            color: FlyMateColors.textSecondary,
            fontSize: 12,
          ),
        ),
        trailing: PopupMenuButton<String>(
          icon: const Icon(
            Icons.more_vert,
            color: FlyMateColors.textSecondary,
          ),
          onSelected: (value) {
            if (value == 'edit') {
              _editCategory(categoryIndex);
            } else if (value == 'delete') {
              _deleteCategory(categoryIndex);
            } else if (value == 'add') {
              _addItem(categoryIndex);
            }
          },
          itemBuilder: (context) => const [
            PopupMenuItem(
              value: 'add',
              child: Text('Add item'),
            ),
            PopupMenuItem(
              value: 'edit',
              child: Text('Rename category'),
            ),
            PopupMenuItem(
              value: 'delete',
              child: Text('Delete category'),
            ),
          ],
        ),
        children: [
          if (category.items.isEmpty)
            const Padding(
              padding: EdgeInsets.all(12),
              child: Text(
                'No items yet. Add something to this category.',
                style: TextStyle(
                  color: FlyMateColors.textSecondary,
                  fontSize: 12,
                ),
              ),
            ),
          ...List.generate(category.items.length, (itemIndex) {
            final item = category.items[itemIndex];

            return Row(
              children: [
                Checkbox(
                  value: item.isPacked,
                  activeColor: FlyMateColors.teal,
                  onChanged: (value) =>
                      _toggleItem(categoryIndex, itemIndex, value),
                ),
                Expanded(
                  child: Text(
                    item.name,
                    style: TextStyle(
                      color: FlyMateColors.ocean,
                      fontSize: 14,
                      decoration: item.isPacked
                          ? TextDecoration.lineThrough
                          : TextDecoration.none,
                    ),
                  ),
                ),
                IconButton(
                  tooltip: 'Edit item',
                  icon: const Icon(
                    Icons.edit_outlined,
                    size: 19,
                    color: FlyMateColors.textSecondary,
                  ),
                  onPressed: () =>
                      _editItem(categoryIndex, itemIndex),
                ),
                IconButton(
                  tooltip: 'Delete item',
                  icon: const Icon(
                    Icons.delete_outline,
                    size: 19,
                    color: FlyMateColors.coral,
                  ),
                  onPressed: () =>
                      _deleteItem(categoryIndex, itemIndex),
                ),
              ],
            );
          }),
          TextButton.icon(
            onPressed: () => _addItem(categoryIndex),
            icon: const Icon(Icons.add),
            label: const Text('Add item'),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: FlyMateColors.background,
      appBar: AppBar(
        title: const Text(
          'Smart Packing Checklist',
          style: TextStyle(
            color: FlyMateColors.ocean,
            fontWeight: FontWeight.bold,
          ),
        ),
        backgroundColor: FlyMateColors.background,
        elevation: 0,
        iconTheme: const IconThemeData(
          color: FlyMateColors.ocean,
        ),
      ),
      body: _isLoading
          ? const Center(child: CircularProgressIndicator())
          : SingleChildScrollView(
        padding: const EdgeInsets.all(20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                color: FlyMateColors.ocean,
                borderRadius: BorderRadius.circular(22),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Text(
                    'Getting ready for',
                    style: TextStyle(
                      color: FlyMateColors.sky,
                      fontSize: 13,
                    ),
                  ),
                  const SizedBox(height: 5),
                  Text(
                    widget.destination,
                    style: const TextStyle(
                      color: Colors.white,
                      fontSize: 25,
                      fontWeight: FontWeight.bold,
                    ),
                  ),
                  const SizedBox(height: 20),
                  Row(
                    mainAxisAlignment:
                    MainAxisAlignment.spaceBetween,
                    children: [
                      const Text(
                        'Packing progress',
                        style: TextStyle(
                          color: Colors.white,
                          fontWeight: FontWeight.w600,
                        ),
                      ),
                      Text(
                        '$_packedItems / $_totalItems',
                        style: const TextStyle(
                          color: FlyMateColors.sky,
                          fontWeight: FontWeight.bold,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 10),
                  ClipRRect(
                    borderRadius: BorderRadius.circular(20),
                    child: LinearProgressIndicator(
                      value: _progress,
                      minHeight: 9,
                      backgroundColor: Colors.white24,
                      valueColor:
                      const AlwaysStoppedAnimation<Color>(
                        FlyMateColors.teal,
                      ),
                    ),
                  ),
                  const SizedBox(height: 8),
                  Text(
                    _totalItems == 0
                        ? 'Add items to start packing.'
                        : '${(_progress * 100).round()}% completed',
                    style: const TextStyle(
                      color: FlyMateColors.sky,
                      fontSize: 12,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 25),
            const Text(
              'Your packing list',
              style: TextStyle(
                color: FlyMateColors.ocean,
                fontSize: 20,
                fontWeight: FontWeight.bold,
              ),
            ),
            const SizedBox(height: 14),
            if (_categories.isEmpty)
              const Padding(
                padding: EdgeInsets.all(20),
                child: Text(
                  'No categories yet. Add your first category!',
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    color: FlyMateColors.textSecondary,
                  ),
                ),
              ),
            ...List.generate(
              _categories.length,
              _buildCategory,
            ),
            const SizedBox(height: 10),
            OutlinedButton.icon(
              onPressed: _addCategory,
              icon: const Icon(Icons.add),
              label: const Text('Add New Category'),
              style: OutlinedButton.styleFrom(
                foregroundColor: FlyMateColors.teal,
                side: const BorderSide(
                  color: FlyMateColors.teal,
                ),
                padding: const EdgeInsets.symmetric(vertical: 15),
                shape: RoundedRectangleBorder(
                  borderRadius: BorderRadius.circular(14),
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class ReminderPlannerScreen extends StatefulWidget {
  final List<dynamic> flights;

  const ReminderPlannerScreen({
    super.key,
    required this.flights,
  });

  @override
  State<ReminderPlannerScreen> createState() =>
      _ReminderPlannerScreenState();
}

class _ReminderPlannerScreenState extends State<ReminderPlannerScreen> {
  static const MethodChannel _channel =
  MethodChannel('com.example.flightsystem/flymate');

  List<TravelReminder> _reminders = [];
  int? _selectedReservationId;
  bool _isLoading = true;
  bool _isSaving = false;

  final List<Map<String, dynamic>> _templates = [
  {
  'title': 'Prepare travel documents',
  'description': 'Check your passport, ID, and travel documents.',
  'hoursBefore': 48,
  'icon': Icons.description_outlined,
},
{
'title': 'Online check-in',
'description': 'Complete your airline online check-in.',
'hoursBefore': 24,
'icon': Icons.flight_takeoff_rounded,
},
{
'title': 'Pack your luggage',
'description': 'Make sure your luggage is ready.',
'hoursBefore': 24,
'icon': Icons.luggage_outlined,
},
{
'title': 'Leave for the airport',
'description': "It's time to head to the airport.",
'hoursBefore': 3,
'icon': Icons.local_taxi_outlined,
},
];

@override
void initState() {
  super.initState();

  if (widget.flights.isNotEmpty) {
    final firstFlight =
    Map<String, dynamic>.from(widget.flights.first as Map);
    _selectedReservationId =
        (firstFlight['reservationId'] as num).toInt();
  }

  _loadReminders();
}
  Future<void> _loadReminders() async {
    try {
      final reminders = await ReminderStorage.loadReminders();

      final now = DateTime.now().millisecondsSinceEpoch;

      // Keep only reminders that haven't fired yet.
      final activeReminders = reminders
          .where((reminder) => reminder.scheduledTime > now)
          .toList();

      // Update persistent storage if expired reminders were found.
      if (activeReminders.length != reminders.length) {
        await ReminderStorage.saveReminders(activeReminders);
      }

      if (!mounted) return;

      setState(() {
        _reminders = activeReminders;
        _isLoading = false;
      });
    } catch (e) {
      if (!mounted) return;

      setState(() => _isLoading = false);
      _showMessage('Could not load your reminders.');
    }
  }

Map<String, dynamic> _flightMap(dynamic flight) {
  return Map<String, dynamic>.from(flight as Map);
}

Map<String, dynamic>? get _selectedFlight {
  for (final flight in widget.flights) {
    final map = _flightMap(flight);
    if ((map['reservationId'] as num).toInt() ==
        _selectedReservationId) {
      return map;
    }
  }
  return null;
}

DateTime? get _departureDate {
  final flight = _selectedFlight;
  if (flight == null) return null;

  final timestamp = (flight['departureTime'] as num).toInt();
  return DateTime.fromMillisecondsSinceEpoch(timestamp).toLocal();
}

List<TravelReminder> get _selectedReminders {
  return _reminders
      .where((r) => r.reservationId == _selectedReservationId)
      .toList()
    ..sort((a, b) => a.scheduledTime.compareTo(b.scheduledTime));
}

void _showMessage(String message) {
  ScaffoldMessenger.of(context).showSnackBar(
    SnackBar(content: Text(message)),
  );
}

Future<void> _saveReminder(TravelReminder reminder) async {
  if (_isSaving) return;

  setState(() => _isSaving = true);

  try {
    // Save the reminder list locally first.
    final index = _reminders.indexWhere((r) => r.id == reminder.id);

    if (index == -1) {
      _reminders.add(reminder);
    } else {
      _reminders[index] = reminder;
    }

    await ReminderStorage.saveReminders(_reminders);

    // Ask Android to schedule the actual notification.
    await _channel.invokeMethod('requestNotificationPermission');

    final exactAlarmAllowed =
        await _channel.invokeMethod<bool>('checkExactAlarmPermission') ??
            false;

    if (!exactAlarmAllowed) {
      await _channel.invokeMethod('openExactAlarmSettings');
      _showMessage(
        'Allow exact alarms in Settings, then return and save this reminder again.',
      );
      return;
    }

    await _channel.invokeMethod('scheduleReminder', {
      'reminderId': reminder.id,
      'reservationId': reminder.reservationId,
      'title': reminder.title,
      'description': reminder.description,
      'triggerAtMillis': reminder.scheduledTime,
    });

    if (mounted) {
      setState(() {});
      _showMessage('Reminder saved and scheduled!');
    }
  } on PlatformException catch (e) {
    _showMessage(e.message ?? 'Could not schedule this reminder.');
  } catch (e) {
    _showMessage('Something went wrong while saving the reminder.');
  } finally {
    if (mounted) {
      setState(() => _isSaving = false);
    }
  }
}

Future<void> _addTemplate(Map<String, dynamic> template) async {
  final departure = _departureDate;

  if (departure == null || _selectedReservationId == null) return;

  final scheduledTime = departure.subtract(
    Duration(hours: template['hoursBefore'] as int),
  );

  if (!scheduledTime.isAfter(DateTime.now())) {
    _showMessage(
      'This reminder time has already passed for this flight.',
    );
    return;
  }

  final reminder = TravelReminder(
    id: DateTime.now().millisecondsSinceEpoch.remainder(2147483647),
    reservationId: _selectedReservationId!,
    title: template['title'] as String,
    description: template['description'] as String,
    scheduledTime: scheduledTime.millisecondsSinceEpoch,
  );

  await _saveReminder(reminder);
}

Future<void> _showReminderDialog({TravelReminder? existing}) async {
  final titleController =
  TextEditingController(text: existing?.title ?? '');
  final descriptionController =
  TextEditingController(text: existing?.description ?? '');

  DateTime selectedDateTime = existing == null
      ? DateTime.now().add(const Duration(hours: 1))
      : DateTime.fromMillisecondsSinceEpoch(
    existing.scheduledTime,
  ).toLocal();

  final formKey = GlobalKey<FormState>();

  await showDialog<void>(
    context: context,
    builder: (dialogContext) {
      return StatefulBuilder(
        builder: (context, setDialogState) {
          return AlertDialog(
            title: Text(
              existing == null ? 'Create Reminder' : 'Edit Reminder',
              style: const TextStyle(
                color: FlyMateColors.ocean,
                fontWeight: FontWeight.bold,
              ),
            ),
            content: Form(
              key: formKey,
              child: SingleChildScrollView(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    TextFormField(
                      controller: titleController,
                      decoration: const InputDecoration(
                        labelText: 'Reminder title',
                        border: OutlineInputBorder(),
                      ),
                      validator: (value) =>
                      value == null || value.trim().isEmpty
                          ? 'Enter a title'
                          : null,
                    ),
                    const SizedBox(height: 12),
                    TextFormField(
                      controller: descriptionController,
                      maxLines: 2,
                      decoration: const InputDecoration(
                        labelText: 'Description',
                        border: OutlineInputBorder(),
                      ),
                    ),
                    const SizedBox(height: 16),
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      leading: const Icon(
                        Icons.calendar_month_rounded,
                        color: FlyMateColors.teal,
                      ),
                      title: const Text('Date'),
                      subtitle: Text(
                        '${selectedDateTime.day.toString().padLeft(2, '0')}/'
                            '${selectedDateTime.month.toString().padLeft(2, '0')}/'
                            '${selectedDateTime.year}',
                      ),
                      onTap: () async {
                        final date = await showDatePicker(
                          context: context,
                          initialDate: selectedDateTime,
                          firstDate: DateTime.now(),
                          lastDate: DateTime.now().add(
                            const Duration(days: 730),
                          ),
                        );

                        if (date != null) {
                          setDialogState(() {
                            selectedDateTime = DateTime(
                              date.year,
                              date.month,
                              date.day,
                              selectedDateTime.hour,
                              selectedDateTime.minute,
                            );
                          });
                        }
                      },
                    ),
                    ListTile(
                      contentPadding: EdgeInsets.zero,
                      leading: const Icon(
                        Icons.access_time_rounded,
                        color: FlyMateColors.teal,
                      ),
                      title: const Text('Time'),
                      subtitle: Text(
                        TimeOfDay.fromDateTime(selectedDateTime)
                            .format(context),
                      ),
                      onTap: () async {
                        final time = await showTimePicker(
                          context: context,
                          initialTime:
                          TimeOfDay.fromDateTime(selectedDateTime),
                        );

                        if (time != null) {
                          setDialogState(() {
                            selectedDateTime = DateTime(
                              selectedDateTime.year,
                              selectedDateTime.month,
                              selectedDateTime.day,
                              time.hour,
                              time.minute,
                            );
                          });
                        }
                      },
                    ),
                  ],
                ),
              ),
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.pop(dialogContext),
                child: const Text('Cancel'),
              ),
              FilledButton(
                onPressed: () async {
                  if (!formKey.currentState!.validate()) return;

                  if (!selectedDateTime.isAfter(DateTime.now())) {
                    _showMessage('Choose a future date and time.');
                    return;
                  }

                  final reminder = TravelReminder(
                    id: existing?.id ??
                        DateTime.now()
                            .millisecondsSinceEpoch
                            .remainder(2147483647),
                    reservationId: _selectedReservationId!,
                    title: titleController.text.trim(),
                    description: descriptionController.text.trim(),
                    scheduledTime:
                    selectedDateTime.millisecondsSinceEpoch,
                  );

                  Navigator.pop(dialogContext);

                  if (existing != null) {
                    await _cancelNativeReminder(existing.id);
                  }

                  await _saveReminder(reminder);
                },
                child: const Text('Save'),
              ),
            ],
          );
        },
      );
    },
  );

  WidgetsBinding.instance.addPostFrameCallback((_) {
    titleController.dispose();
    descriptionController.dispose();
  });
}

Future<void> _cancelNativeReminder(int reminderId) async {
  try {
    await _channel.invokeMethod(
      'cancelReminder',
      {'reminderId': reminderId},
    );
  } catch (_) {
    // The local reminder can still be removed if cancellation fails.
  }
}

Future<void> _deleteReminder(TravelReminder reminder) async {
  await _cancelNativeReminder(reminder.id);

  setState(() {
    _reminders.removeWhere((r) => r.id == reminder.id);
  });

  await ReminderStorage.saveReminders(_reminders);
  _showMessage('Reminder deleted.');
}

String _formatDateTime(int timestamp) {
  final date = DateTime.fromMillisecondsSinceEpoch(timestamp).toLocal();

  final dateText =
      '${date.day.toString().padLeft(2, '0')}/'
      '${date.month.toString().padLeft(2, '0')}/'
      '${date.year}';

  final timeText = TimeOfDay.fromDateTime(date).format(context);

  return '$dateText at $timeText';
}

@override
Widget build(BuildContext context) {
  final flight = _selectedFlight;
  final departure = _departureDate;

  return Scaffold(
    appBar: AppBar(
      title: const Text(
        'Travel Reminders',
        style: TextStyle(
          color: FlyMateColors.ocean,
          fontWeight: FontWeight.bold,
        ),
      ),
      backgroundColor: FlyMateColors.background,
      foregroundColor: FlyMateColors.ocean,
      elevation: 0,
    ),
    floatingActionButton: widget.flights.isEmpty
        ? null
        : FloatingActionButton.extended(
      onPressed: _isSaving ? null : () => _showReminderDialog(),
      backgroundColor: FlyMateColors.teal,
      foregroundColor: Colors.white,
      icon: const Icon(Icons.add_rounded),
      label: const Text('Custom reminder'),
    ),
    body: _isLoading
        ? const Center(child: CircularProgressIndicator())
        : widget.flights.isEmpty
        ? const Center(
      child: Padding(
        padding: EdgeInsets.all(24),
        child: Text(
          'You need an upcoming flight to create travel reminders.',
          textAlign: TextAlign.center,
          style: TextStyle(
            color: FlyMateColors.textSecondary,
            fontSize: 15,
          ),
        ),
      ),
    )
        : ListView(
      padding: const EdgeInsets.fromLTRB(20, 12, 20, 100),
      children: [
        if (widget.flights.length > 1) ...[
          const Text(
            'Choose your flight',
            style: TextStyle(
              color: FlyMateColors.ocean,
              fontWeight: FontWeight.bold,
              fontSize: 16,
            ),
          ),
          const SizedBox(height: 8),
          DropdownButtonFormField<int>(
            initialValue: _selectedReservationId,
            isExpanded: true,
            decoration: InputDecoration(
              filled: true,
              fillColor: Colors.white,
              border: OutlineInputBorder(
                borderRadius: BorderRadius.circular(14),
                borderSide: BorderSide.none,
              ),
            ),
            items: widget.flights.map((item) {
              final map = _flightMap(item);
              return DropdownMenuItem<int>(
                value: (map['reservationId'] as num).toInt(),
                child: Text(
                  map['destination']?.toString() ?? 'Flight',
                  overflow: TextOverflow.ellipsis,
                ),
              );
            }).toList(),
            onChanged: (value) {
              setState(() => _selectedReservationId = value);
            },
          ),
          const SizedBox(height: 18),
        ],
        if (flight != null && departure != null)
          Container(
            padding: const EdgeInsets.all(18),
            decoration: BoxDecoration(
              color: FlyMateColors.ocean,
              borderRadius: BorderRadius.circular(20),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'REMINDERS FOR YOUR FLIGHT',
                  style: TextStyle(
                    color: FlyMateColors.sky,
                    fontSize: 11,
                    letterSpacing: 1,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  flight['destination']?.toString() ?? 'Destination',
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 22,
                    fontWeight: FontWeight.bold,
                  ),
                ),
                const SizedBox(height: 5),
                Text(
                  'Departure: ${_formatDateTime(departure.millisecondsSinceEpoch)}',
                  style: const TextStyle(
                    color: FlyMateColors.sky,
                    fontSize: 13,
                  ),
                ),
              ],
            ),
          ),
        const SizedBox(height: 24),
        const Text(
          'Suggested reminders',
          style: TextStyle(
            color: FlyMateColors.ocean,
            fontSize: 19,
            fontWeight: FontWeight.bold,
          ),
        ),
        const SizedBox(height: 6),
        const Text(
          'Add a reminder based on your flight departure.',
          style: TextStyle(
            color: FlyMateColors.textSecondary,
            fontSize: 13,
          ),
        ),
        const SizedBox(height: 12),
        ..._templates.map((template) {
          final hours = template['hoursBefore'] as int;

          return Card(
            color: Colors.white,
            elevation: 0,
            margin: const EdgeInsets.only(bottom: 10),
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
              side: const BorderSide(
                color: Color(0xFFE7EEF3),
              ),
            ),
            child: ListTile(
              leading: CircleAvatar(
                backgroundColor: FlyMateColors.sky,
                child: Icon(
                  template['icon'] as IconData,
                  color: FlyMateColors.ocean,
                ),
              ),
              title: Text(
                template['title'] as String,
                style: const TextStyle(
                  color: FlyMateColors.ocean,
                  fontWeight: FontWeight.w600,
                ),
              ),
              subtitle: Text('$hours hours before departure'),
              trailing: IconButton(
                tooltip: 'Add reminder',
                onPressed: _isSaving
                    ? null
                    : () => _addTemplate(template),
                icon: const Icon(
                  Icons.add_circle_outline_rounded,
                  color: FlyMateColors.teal,
                ),
              ),
            ),
          );
        }),
        const SizedBox(height: 18),
        const Text(
          'Your reminders',
          style: TextStyle(
            color: FlyMateColors.ocean,
            fontSize: 19,
            fontWeight: FontWeight.bold,
          ),
        ),
        const SizedBox(height: 10),
        if (_selectedReminders.isEmpty)
          Container(
            padding: const EdgeInsets.all(20),
            decoration: BoxDecoration(
              color: Colors.white,
              borderRadius: BorderRadius.circular(16),
            ),
            child: const Text(
              'No reminders for this flight yet. Add a suggestion or create your own.',
              textAlign: TextAlign.center,
              style: TextStyle(
                color: FlyMateColors.textSecondary,
              ),
            ),
          ),
        ..._selectedReminders.map((reminder) {
          return Card(
            color: Colors.white,
            elevation: 0,
            margin: const EdgeInsets.only(bottom: 10),
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
              side: const BorderSide(
                color: Color(0xFFE7EEF3),
              ),
            ),
            child: ListTile(
              leading: const CircleAvatar(
                backgroundColor: FlyMateColors.sand,
                child: Icon(
                  Icons.notifications_active_outlined,
                  color: FlyMateColors.ocean,
                ),
              ),
              title: Text(
                reminder.title,
                style: const TextStyle(
                  color: FlyMateColors.ocean,
                  fontWeight: FontWeight.w600,
                ),
              ),
              subtitle: Text(
                '${_formatDateTime(reminder.scheduledTime)}\n'
                    '${reminder.description}',
              ),
              isThreeLine: true,
              trailing: PopupMenuButton<String>(
                onSelected: (value) {
                  if (value == 'edit') {
                    _showReminderDialog(existing: reminder);
                  } else if (value == 'delete') {
                    _deleteReminder(reminder);
                  }
                },
                itemBuilder: (context) => const [
                  PopupMenuItem(
                    value: 'edit',
                    child: Text('Edit'),
                  ),
                  PopupMenuItem(
                    value: 'delete',
                    child: Text('Delete'),
                  ),
                ],
              ),
            ),
          );
        }),
      ],
    ),
  );
}
}


//journals

class TravelJournalScreen extends StatefulWidget {
  const TravelJournalScreen({super.key});

  @override
  State<TravelJournalScreen> createState() =>
      _TravelJournalScreenState();
}

class _TravelJournalScreenState extends State<TravelJournalScreen> {
  static const MethodChannel _channel =
  MethodChannel('com.example.flightsystem/flymate');

  List<Map<String, dynamic>> _entries = [];
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _loadEntries();
  }

  Future<void> _loadEntries() async {
    try {
      final saved =
      await _channel.invokeMethod<String>('loadJournal');

      final List<dynamic> decoded =
      saved == null || saved.isEmpty ? [] : jsonDecode(saved);

      if (!mounted) return;

      setState(() {
        _entries = decoded
            .map((item) => Map<String, dynamic>.from(item))
            .toList();
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() => _loading = false);
      _message('Could not load journal entries.');
    }
  }

  Future<void> _saveEntries() async {
    await _channel.invokeMethod('saveJournal', {
      'entries': jsonEncode(_entries),
    });
  }

  void _message(String message) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(message)),
    );
  }

  Future<void> _showEntryDialog({Map<String, dynamic>? existing}) async {
    final titleController =
    TextEditingController(text: existing?['title'] ?? '');
    final destinationController =
    TextEditingController(text: existing?['destination'] ?? '');
    final notesController =
    TextEditingController(text: existing?['notes'] ?? '');

    DateTime selectedDate = existing == null
        ? DateTime.now()
        : DateTime.fromMillisecondsSinceEpoch(
      existing['date'] as int,
    );

    final formKey = GlobalKey<FormState>();

    await showDialog<void>(
      context: context,
      builder: (dialogContext) {
        return StatefulBuilder(
          builder: (context, setDialogState) {
            return AlertDialog(
              title: Text(
                existing == null ? 'New Travel Memory' : 'Edit Memory',
                style: const TextStyle(
                  color: FlyMateColors.ocean,
                  fontWeight: FontWeight.bold,
                ),
              ),
              content: Form(
                key: formKey,
                child: SingleChildScrollView(
                  child: Column(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      TextFormField(
                        controller: titleController,
                        decoration: const InputDecoration(
                          labelText: 'Memory title',
                          border: OutlineInputBorder(),
                        ),
                        validator: (value) =>
                        value == null || value.trim().isEmpty
                            ? 'Enter a title'
                            : null,
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        controller: destinationController,
                        decoration: const InputDecoration(
                          labelText: 'Destination',
                          border: OutlineInputBorder(),
                        ),
                        validator: (value) =>
                        value == null || value.trim().isEmpty
                            ? 'Enter a destination'
                            : null,
                      ),
                      const SizedBox(height: 12),
                      ListTile(
                        contentPadding: EdgeInsets.zero,
                        leading: const Icon(
                          Icons.calendar_month_rounded,
                          color: FlyMateColors.teal,
                        ),
                        title: const Text('Travel date'),
                        subtitle: Text(
                          '${selectedDate.day.toString().padLeft(2, '0')}/'
                              '${selectedDate.month.toString().padLeft(2, '0')}/'
                              '${selectedDate.year}',
                        ),
                        onTap: () async {
                          final date = await showDatePicker(
                            context: context,
                            initialDate: selectedDate,
                            firstDate: DateTime(2000),
                            lastDate: DateTime.now().add(
                              const Duration(days: 3650),
                            ),
                          );

                          if (date != null) {
                            setDialogState(() {
                              selectedDate = date;
                            });
                          }
                        },
                      ),
                      const SizedBox(height: 8),
                      TextFormField(
                        controller: notesController,
                        maxLines: 4,
                        decoration: const InputDecoration(
                          labelText: 'Your memories and notes',
                          hintText: 'What made this trip special?',
                          border: OutlineInputBorder(),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              actions: [
                TextButton(
                  onPressed: () => Navigator.pop(dialogContext),
                  child: const Text('Cancel'),
                ),
                FilledButton(
                  onPressed: () async {
                    if (!formKey.currentState!.validate()) return;

                    final entry = <String, dynamic>{
                      'id': existing?['id'] ??
                          DateTime.now().microsecondsSinceEpoch,
                      'title': titleController.text.trim(),
                      'destination': destinationController.text.trim(),
                      'notes': notesController.text.trim(),
                      'date': selectedDate.millisecondsSinceEpoch,
                    };

                    Navigator.pop(dialogContext);

                    setState(() {
                      if (existing == null) {
                        _entries.insert(0, entry);
                      } else {
                        final index = _entries.indexWhere(
                              (item) => item['id'] == existing['id'],
                        );
                        if (index != -1) {
                          _entries[index] = entry;
                        }
                      }
                    });

                    try {
                      await _saveEntries();
                      if (mounted) {
                        _message(existing == null
                            ? 'Memory saved!'
                            : 'Memory updated!');
                      }
                    } catch (e) {
                      if (mounted) {
                        _message('Could not save this memory.');
                      }
                    }
                  },
                  child: const Text('Save'),
                ),
              ],
            );
          },
        );
      },
    );

    WidgetsBinding.instance.addPostFrameCallback((_) {
      titleController.dispose();
      destinationController.dispose();
      notesController.dispose();
    });
  }

  Future<void> _deleteEntry(Map<String, dynamic> entry) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Delete memory?'),
        content: const Text(
          'This travel memory will be permanently deleted.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Cancel'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text(
              'Delete',
              style: TextStyle(color: Colors.red),
            ),
          ),
        ],
      ),
    );

    if (confirmed != true) return;

    final oldEntries = List<Map<String, dynamic>>.from(_entries);

    setState(() {
      _entries.removeWhere((item) => item['id'] == entry['id']);
    });

    try {
      await _saveEntries();
      if (mounted) _message('Memory deleted.');
    } catch (e) {
      if (!mounted) return;
      setState(() => _entries = oldEntries);
      _message('Could not delete this memory.');
    }
  }

  String _formatDate(int timestamp) {
    final date = DateTime.fromMillisecondsSinceEpoch(timestamp);
    return '${date.day.toString().padLeft(2, '0')}/'
        '${date.month.toString().padLeft(2, '0')}/'
        '${date.year}';
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text(
          'Travel Journal',
          style: TextStyle(
            color: FlyMateColors.ocean,
            fontWeight: FontWeight.bold,
          ),
        ),
        backgroundColor: FlyMateColors.background,
        foregroundColor: FlyMateColors.ocean,
        elevation: 0,
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _showEntryDialog(),
        backgroundColor: FlyMateColors.teal,
        foregroundColor: Colors.white,
        icon: const Icon(Icons.add_rounded),
        label: const Text('New Memory'),
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator())
          : _entries.isEmpty
          ? Center(
        child: Padding(
          padding: const EdgeInsets.all(28),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const Icon(
                Icons.auto_stories_rounded,
                size: 65,
                color: FlyMateColors.teal,
              ),
              const SizedBox(height: 16),
              const Text(
                'Your travel story starts here!',
                style: TextStyle(
                  color: FlyMateColors.ocean,
                  fontSize: 19,
                  fontWeight: FontWeight.bold,
                ),
              ),
              const SizedBox(height: 8),
              const Text(
                'Save your favorite destinations, '
                    'special moments, and travel memories.',
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: FlyMateColors.textSecondary,
                ),
              ),
            ],
          ),
        ),
      )
          : ListView.builder(
        padding: const EdgeInsets.fromLTRB(18, 16, 18, 100),
        itemCount: _entries.length,
        itemBuilder: (context, index) {
          final entry = _entries[index];

          return Card(
            color: Colors.white,
            elevation: 0,
            margin: const EdgeInsets.only(bottom: 14),
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(18),
              side: const BorderSide(
                color: Color(0xFFE7EEF3),
              ),
            ),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      const CircleAvatar(
                        backgroundColor: FlyMateColors.sky,
                        child: Icon(
                          Icons.flight_rounded,
                          color: FlyMateColors.ocean,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment:
                          CrossAxisAlignment.start,
                          children: [
                            Text(
                              entry['title'] as String,
                              style: const TextStyle(
                                color: FlyMateColors.ocean,
                                fontWeight: FontWeight.bold,
                                fontSize: 16,
                              ),
                            ),
                            Text(
                              entry['destination'] as String,
                              style: const TextStyle(
                                color: FlyMateColors.teal,
                                fontWeight: FontWeight.w600,
                              ),
                            ),
                          ],
                        ),
                      ),
                      PopupMenuButton<String>(
                        onSelected: (value) {
                          if (value == 'edit') {
                            _showEntryDialog(existing: entry);
                          } else if (value == 'delete') {
                            _deleteEntry(entry);
                          }
                        },
                        itemBuilder: (context) => const [
                          PopupMenuItem(
                            value: 'edit',
                            child: Text('Edit'),
                          ),
                          PopupMenuItem(
                            value: 'delete',
                            child: Text('Delete'),
                          ),
                        ],
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Row(
                    children: [
                      const Icon(
                        Icons.calendar_today_rounded,
                        size: 15,
                        color: FlyMateColors.textSecondary,
                      ),
                      const SizedBox(width: 7),
                      Text(
                        _formatDate(entry['date'] as int),
                        style: const TextStyle(
                          color: FlyMateColors.textSecondary,
                          fontSize: 12,
                        ),
                      ),
                    ],
                  ),
                  if ((entry['notes'] as String).isNotEmpty) ...[
                    const SizedBox(height: 12),
                    Text(
                      entry['notes'] as String,
                      style: const TextStyle(
                        color: FlyMateColors.ocean,
                        height: 1.5,
                      ),
                    ),
                  ],
                ],
              ),
            ),
          );
        },
      ),
    );
  }
}



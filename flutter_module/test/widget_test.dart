
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:flutter_module/main.dart';

void main() {
  testWidgets('FlyMate dashboard displays correctly',
          (WidgetTester tester) async {
        // Set a large screen size for the test.
        tester.view.physicalSize = const Size(1200, 2000);
        tester.view.devicePixelRatio = 1;

        addTearDown(tester.view.resetPhysicalSize);
        addTearDown(tester.view.resetDevicePixelRatio);

        await tester.pumpWidget(const FlyMateApp());
        await tester.pump(const Duration(milliseconds: 100));

        expect(find.text('FlyMate'), findsOneWidget);
        expect(find.text('Your travel toolkit'), findsOneWidget);

        expect(find.text('Flight Countdown'), findsOneWidget);
        expect(find.text('Packing Checklist'), findsOneWidget);
        expect(find.text('Travel Reminders'), findsOneWidget);
        expect(find.text('Travel Journal'), findsOneWidget);
      });
}

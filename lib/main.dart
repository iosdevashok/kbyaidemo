import 'package:flutter/material.dart';
import 'package:kbyaidemo/id_card_screen.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'ID Card Recognition',
      theme: ThemeData(useMaterial3: true, brightness: Brightness.dark),
      home: IdCardScreen(title: 'ID Card Recognition'),
    );
  }
}

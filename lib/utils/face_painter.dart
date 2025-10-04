import 'dart:convert';

import 'package:flutter/material.dart';

class FacePainter extends CustomPainter {
  dynamic idResults;
  FacePainter({required this.idResults});

  @override
  void paint(Canvas canvas, Size size) {
    if (idResults != null) {
      var paint = Paint();

      paint.color = const Color.fromARGB(0xff, 0xff, 0, 0);
      paint.style = PaintingStyle.stroke;
      paint.strokeWidth = 3;

      if (idResults['results'] != null) {
        Map<String, dynamic> jsonData = jsonDecode(
          idResults['results'].toString(),
        );
        int x1 = jsonData["Position"]["x1"];
        int y1 = jsonData["Position"]["y1"];
        int x2 = jsonData["Position"]["x2"];
        int y2 = jsonData["Position"]["y2"];

        int frameWidth = idResults['frameWidth'];
        int frameHeight = idResults['frameHeight'];
        double xScale = frameWidth / size.width;
        double yScale = frameHeight / size.height;

        String title = "";
        Color color = const Color.fromARGB(0xff, 0, 0xff, 0);
        title = "Quality: ${jsonData["Quality"]}";

        TextSpan span = TextSpan(
          style: TextStyle(color: color, fontSize: 20),
          text: title,
        );

        TextPainter tp = TextPainter(
          text: span,
          textAlign: TextAlign.left,
          textDirection: TextDirection.ltr,
        );

        tp.layout();
        tp.paint(canvas, Offset(x1 / xScale, y1 / yScale - 30));
        paint.color = color;

        canvas.drawRect(
          Offset(x1 / xScale, y1 / yScale) &
              Size((x2 - x1) / xScale, (y2 - y1) / yScale),
          paint,
        );
      }
    }
  }

  @override
  bool shouldRepaint(CustomPainter oldDelegate) => true;
}

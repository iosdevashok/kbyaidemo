import 'dart:async';
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:kbyaidemo/idcard_detection_interface.dart';
import 'package:kbyaidemo/utils/face_painter.dart';
import 'package:kbyaidemo/view/id_card_detection_view.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:flutter_json_viewer/flutter_json_viewer.dart';

class IDCardRecognitionView extends StatefulWidget {
  final IDCardDetectionViewController? idcardDetectionViewController;

  const IDCardRecognitionView({super.key, this.idcardDetectionViewController});

  @override
  State<StatefulWidget> createState() => IDCardRecognitionViewState();
}

class IDCardRecognitionViewState extends State<IDCardRecognitionView> {
  IDCardDetectionViewController? idcardDetectionViewController;
  dynamic _idResults;
  bool _recognized = false;
  dynamic _documentJson;
  dynamic _documentImage;
  dynamic _portraitImage;

  @override
  void initState() {
    super.initState();
  }

  Future<void> idcardRecognitionStart() async {
    final prefs = await SharedPreferences.getInstance();
    var cameraLens = prefs.getInt("camera_lens");

    setState(() {
      _idResults = null;
      _recognized = false;
    });

    await idcardDetectionViewController?.startCamera(cameraLens ?? 1);
  }

  Future<bool> onIDCardResult(results) async {
    if (_recognized == true) {
      return false;
    }

    if (!mounted) return false;

    setState(() {
      _idResults = results;
    });

    bool recognized = false;
    dynamic documentImage = "";
    dynamic portraitImage = "";
    dynamic documentJson;

    if (results['results'] != null) {
      Map<String, dynamic> jsonData = jsonDecode(results['results'].toString());
      int quality = jsonData["Quality"];
      if (quality > 80) {
        recognized = true;
        documentImage = jsonData["Images"]["Document"];
        portraitImage = jsonData["Images"]["Portrait"];
        documentJson = jsonData;
      }
    }

    Future.delayed(const Duration(milliseconds: 100), () {
      if (!mounted) return false;
      setState(() {
        _recognized = recognized;
      });
      if (recognized) {
        idcardDetectionViewController?.stopCamera();
        setState(() {
          _idResults = null;
          _documentImage = base64Decode(documentImage);
          _portraitImage = base64Decode(portraitImage);
          _documentJson = documentJson;
        });
      }
    });

    return recognized;
  }

  @override
  Widget build(BuildContext context) {
    return PopScope(
      canPop: true,
      onPopInvokedWithResult: (didPop, result) {
        if (didPop) {
          debugPrint('Screen popped with result: $result');
          idcardDetectionViewController?.stopCamera();
        } else {
          debugPrint('Pop was prevented');
        }
      },

      child: Scaffold(
        appBar: AppBar(
          title: const Text('ID Card Recognition'),
          toolbarHeight: 70,
          centerTitle: true,
        ),
        body: Stack(
          children: <Widget>[
            IDCardDetectionView(idcardRecognitionViewState: this),
            SizedBox(
              width: double.infinity,
              height: double.infinity,
              child: CustomPaint(painter: FacePainter(idResults: _idResults)),
            ),
            Visibility(
              visible: _recognized,
              child: Container(
                color: Theme.of(context).colorScheme.surface,
                child: ListView(
                  children: [
                    _portraitImage != null
                        ? Column(
                            children: [
                              ClipRRect(
                                borderRadius: BorderRadius.circular(8.0),
                                child: Image.memory(
                                  _portraitImage,
                                  width: 160,
                                  height: 160,
                                ),
                              ),
                              const SizedBox(height: 5),
                              const Text('Portrait'),
                            ],
                          )
                        : const SizedBox(height: 1),
                    _documentImage != null
                        ? Column(
                            children: [
                              ClipRRect(
                                borderRadius: BorderRadius.circular(8.0),
                                child: Image.memory(
                                  _documentImage,
                                  width: 160,
                                  height: 160,
                                ),
                              ),
                              const SizedBox(height: 5),
                              const Text('Document'),
                            ],
                          )
                        : const SizedBox(height: 1),
                    JsonViewer(_documentJson),
                  ],
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

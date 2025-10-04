import 'package:flutter/material.dart';
import 'package:flutter/foundation.dart';
import 'package:kbyaidemo/idcard_detection_interface.dart';
import 'package:kbyaidemo/view/id_card_recognition_view.dart';

class IDCardDetectionView extends StatefulWidget
    implements IDCardDetectionInterface {
  final IDCardRecognitionViewState idcardRecognitionViewState;

  const IDCardDetectionView({
    super.key,
    required this.idcardRecognitionViewState,
  });

  @override
  Future<void> onIDCardResult(results) async {
    await idcardRecognitionViewState.onIDCardResult(results);
  }

  @override
  State<StatefulWidget> createState() => _IDCardDetectionViewState();
}

class _IDCardDetectionViewState extends State<IDCardDetectionView> {
  @override
  Widget build(BuildContext context) {
    if (defaultTargetPlatform == TargetPlatform.android) {
      return AndroidView(
        viewType: 'idcarddetectionview',
        onPlatformViewCreated: _onPlatformViewCreated,
      );
    } else {
      return UiKitView(
        viewType: 'idcarddetectionview',
        onPlatformViewCreated: _onPlatformViewCreated,
      );
    }
  }

  void _onPlatformViewCreated(int id) async {
    var cameraLens = 0;

    widget.idcardRecognitionViewState.idcardDetectionViewController =
        IDCardDetectionViewController(id, widget);

    await widget.idcardRecognitionViewState.idcardDetectionViewController
        ?.initHandler();

    await widget.idcardRecognitionViewState.idcardDetectionViewController
        ?.startCamera(cameraLens);
  }
}

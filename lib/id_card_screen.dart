import 'dart:io' show Platform;
import 'dart:async';
import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter_json_viewer/flutter_json_viewer.dart';
import 'package:flutter_exif_rotation/flutter_exif_rotation.dart';
import 'package:image_picker/image_picker.dart';
import 'package:kbyaidemo/idsdk_plugin.dart';
import 'package:kbyaidemo/licence_key.dart';
import 'package:kbyaidemo/view/id_card_recognition_view.dart';

class IdCardScreen extends StatefulWidget {
  final String title;

  const IdCardScreen({super.key, required this.title});

  @override
  IdCardScreenState createState() => IdCardScreenState();
}

class IdCardScreenState extends State<IdCardScreen> {
  final IDsdkPlugin _idsdkPlugin = IDsdkPlugin();
  bool visibleWarning = false;
  int facepluginState = -1;
  String warningState = "";
  dynamic documentJson;

  @override
  void initState() {
    super.initState();

    init();
  }

  Future<void> init() async {
    try {
      if (Platform.isAndroid) {
        await _idsdkPlugin
            .setActivation(androidLicenceKey)
            .then((value) => facepluginState = value ?? -1);
      } else {
        await _idsdkPlugin
            .setActivation(ioslicenceKey)
            .then((value) => facepluginState = value ?? -1);
      }

      if (facepluginState == 0) {
        await _idsdkPlugin.init().then(
          (value) => facepluginState = value ?? -1,
        );
      }
    } catch (e) {}

    if (!mounted) return;

    if (facepluginState == -1) {
      warningState = "Invalid license!";
      visibleWarning = true;
    } else if (facepluginState == -2) {
      warningState = "License expired!";
      visibleWarning = true;
    } else if (facepluginState == -3) {
      warningState = "Invalid license!";
      visibleWarning = true;
    } else if (facepluginState == -4) {
      warningState = "No activated!";
      visibleWarning = true;
    } else if (facepluginState == -5) {
      warningState = "Init error!";
      visibleWarning = true;
    }

    setState(() {
      warningState = warningState;
    });
  }

  Future idcardRecognitionFromFile() async {
    try {
      final image = await ImagePicker().pickImage(source: ImageSource.gallery);
      if (image == null) return;

      var rotatedImage = await FlutterExifRotation.rotateImage(
        path: image.path,
      );
      final results = await _idsdkPlugin.idcardRecognition(rotatedImage.path);
      if (results != null) {
        setState(() {
          documentJson = jsonDecode(results['results'].toString());
        });
      }
    } catch (e) {}
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('ID Card Recognition'),
        toolbarHeight: 70,
        centerTitle: true,
      ),
      body: ListView(
        children: [
          Container(
            margin: const EdgeInsets.only(left: 16.0, right: 16.0),
            child: const Card(
              color: Color.fromARGB(255, 0x49, 0x45, 0x4F),
              child: ListTile(
                leading: Icon(Icons.tips_and_updates),
                subtitle: Text(
                  'KBY-AI offers SDKs for face recognition, liveness detection, and id document recognition.',
                  style: TextStyle(fontSize: 13),
                ),
              ),
            ),
          ),
          SizedBox(height: 10),
          Container(
            margin: const EdgeInsets.only(left: 16.0, right: 16.0),
            child: Row(
              children: <Widget>[
                Expanded(
                  flex: 1,
                  child: ElevatedButton.icon(
                    label: const Text('Gallery'),
                    icon: const Icon(Icons.person_add),
                    style: ElevatedButton.styleFrom(
                      padding: const EdgeInsets.only(top: 10, bottom: 10),
                      backgroundColor: Theme.of(
                        context,
                      ).colorScheme.primaryContainer,
                      shape: const RoundedRectangleBorder(
                        borderRadius: BorderRadius.all(Radius.circular(12.0)),
                      ),
                    ),
                    onPressed: idcardRecognitionFromFile,
                  ),
                ),
                const SizedBox(width: 20),
                Expanded(
                  flex: 1,
                  child: ElevatedButton.icon(
                    label: const Text('Camera'),
                    icon: const Icon(Icons.person_search),
                    style: ElevatedButton.styleFrom(
                      padding: const EdgeInsets.only(top: 10, bottom: 10),
                      backgroundColor: Theme.of(
                        context,
                      ).colorScheme.primaryContainer,
                      shape: const RoundedRectangleBorder(
                        borderRadius: BorderRadius.all(Radius.circular(12.0)),
                      ),
                    ),
                    onPressed: () {
                      Navigator.push(
                        context,
                        MaterialPageRoute(
                          builder: (context) => IDCardRecognitionView(),
                        ),
                      );
                    },
                  ),
                ),
              ],
            ),
          ),
          SizedBox(height: 10),
          if (documentJson != null) JsonViewer(documentJson),
        ],
      ),
    );
  }
}

import 'idsdk_plugin_method_channel.dart';
import 'package:plugin_platform_interface/plugin_platform_interface.dart';

abstract class IDsdkPluginPlatform extends PlatformInterface {
  IDsdkPluginPlatform() : super(token: _token);

  static final Object _token = Object();

  static IDsdkPluginPlatform _instance = MethodChannelIDsdkPlugin();
  static IDsdkPluginPlatform get instance => _instance;

  static set instance(IDsdkPluginPlatform instance) {
    PlatformInterface.verifyToken(instance, _token);
    _instance = instance;
  }

  Future<String?> getPlatformVersion() {
    throw UnimplementedError('platformVersion() has not been implemented.');
  }

  Future<int?> setActivation(String license) {
    throw UnimplementedError('setActivation() has not been implemented.');
  }

  Future<int?> init() {
    throw UnimplementedError('init() has not been implemented.');
  }

  Future<dynamic> idcardRecognition(String imagePath) {
    throw UnimplementedError('idcardRecognition() has not been implemented.');
  }
}

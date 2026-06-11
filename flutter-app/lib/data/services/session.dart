import '../models/auth_models.dart';
import 'chat_socket.dart';

class Session {
  Session._();

  static final Session _instance = Session._();
  static Session get instance => _instance;

  static const String baseUrl = 'http://112.126.27.217';

  String? token;
  StudentUser? currentUser;

  Map<String, String> get headers => {
        'Content-Type': 'application/json',
        if (token != null) 'Authorization': 'Bearer $token',
      };

  bool get isLoggedIn => token != null && token!.isNotEmpty;

  void logout() {
    // 断开实时聊天长连接（覆盖所有登出路径）
    ChatSocketService.instance.disconnect();
    token = null;
    currentUser = null;
  }
}

import 'dart:async';
import 'dart:convert';
import 'dart:math';
import 'package:flutter/foundation.dart';
import 'package:stomp_dart_client/stomp_dart_client.dart';
import '../models/chat_models.dart';
import 'session.dart';

/// 实时聊天 STOMP over WebSocket 客户端（单例）。
///
/// 替代原 5s 轮询：登录后建立长连接，订阅 `/user/queue/**` 接收服务端主动推送；
/// 发消息走 `/app/chat`。断线由 stomp_dart_client 自动重连，重连后通过 [onReconnected]
/// 通知页面走 REST 补拉离线消息。`im` 未启用 / 连接失败时，页面回退到 REST（见 chat_page）。
class ChatSocketService {
  static final ChatSocketService instance = ChatSocketService._();
  ChatSocketService._();

  StompClient? _client;
  bool _connected = false;

  bool get connected => _connected;

  // ── 对外广播流 ──
  final _messages = StreamController<AppMessageVo>.broadcast();
  final _unread = StreamController<int>.broadcast();
  final _acks = StreamController<ChatAck>.broadcast();
  final _reads = StreamController<ReadReceipt>.broadcast();
  final _reconnected = StreamController<void>.broadcast();

  /// 收到的新消息（mine=false）。
  Stream<AppMessageVo> get messages => _messages.stream;

  /// 未读总数变化。
  Stream<int> get unreadTotal => _unread.stream;

  /// 发送回执（clientMsgId → messageId）。
  Stream<ChatAck> get acks => _acks.stream;

  /// 对方已读回执。
  Stream<ReadReceipt> get reads => _reads.stream;

  /// 重连成功事件（页面据此 REST 补拉离线消息）。
  Stream<void> get onReconnected => _reconnected.stream;

  /// 建立连接（幂等）。登录后或进入主页时调用。
  void connect() {
    if (_client != null) return;
    final token = Session.instance.token;
    if (token == null || token.isEmpty) return;

    // http(s)://host → ws(s)://host/ws?token=xxx
    final wsBase = Session.baseUrl.replaceFirst('http', 'ws');
    final url = '$wsBase/ws?token=$token';

    _client = StompClient(
      config: StompConfig(
        url: url,
        onConnect: _onConnect,
        onWebSocketError: (e) {
          _connected = false;
          debugPrint('[ChatSocket] WebSocket 错误: $e');
        },
        onStompError: (f) => debugPrint('[ChatSocket] STOMP 错误: ${f.body}'),
        onDisconnect: (_) {
          _connected = false;
          debugPrint('[ChatSocket] 连接断开');
        },
        stompConnectHeaders: {'Authorization': 'Bearer $token'},
        reconnectDelay: const Duration(seconds: 5),
        heartbeatIncoming: const Duration(seconds: 10),
        heartbeatOutgoing: const Duration(seconds: 10),
      ),
    );
    _client!.activate();
  }

  void _onConnect(StompFrame frame) {
    final wasConnected = _connected;
    _connected = true;
    debugPrint('[ChatSocket] 已连接');

    _client!.subscribe(
      destination: '/user/queue/messages',
      callback: (f) => _emit(f.body, (m) => _messages.add(AppMessageVo.fromJson(m))),
    );
    _client!.subscribe(
      destination: '/user/queue/unread',
      callback: (f) => _emit(f.body, (m) => _unread.add((m['total'] as num?)?.toInt() ?? 0)),
    );
    _client!.subscribe(
      destination: '/user/queue/ack',
      callback: (f) => _emit(f.body, (m) => _acks.add(ChatAck.fromJson(m))),
    );
    _client!.subscribe(
      destination: '/user/queue/read',
      callback: (f) => _emit(f.body, (m) => _reads.add(ReadReceipt.fromJson(m))),
    );

    // 仅在「断线后重连」时触发补拉，首次连接由页面自身 REST 首屏负责
    if (wasConnected == false && _hadConnectedBefore) {
      _reconnected.add(null);
    }
    _hadConnectedBefore = true;
  }

  bool _hadConnectedBefore = false;

  void _emit(String? body, void Function(Map<String, dynamic>) handler) {
    if (body == null || body.isEmpty) return;
    try {
      final decoded = jsonDecode(body);
      if (decoded is Map<String, dynamic>) handler(decoded);
    } catch (e) {
      debugPrint('[ChatSocket] 解析失败: $e');
    }
  }

  /// 发送一条消息。返回本地生成的 clientMsgId，供乐观上屏与回执回填。
  String sendChat({
    required int receiverId,
    required int goodsId,
    int? orderId,
    required String content,
  }) {
    final clientMsgId = _genClientMsgId();
    final body = <String, dynamic>{
      'clientMsgId': clientMsgId,
      'receiverId': receiverId,
      'goodsId': goodsId,
      'content': content,
    };
    if (orderId != null) body['orderId'] = orderId;
    _client?.send(destination: '/app/chat', body: jsonEncode(body));
    return clientMsgId;
  }

  /// 应用层送达确认。
  void sendAck(int messageId) {
    _client?.send(destination: '/app/ack', body: jsonEncode({'messageId': messageId}));
  }

  /// 上报会话已读。
  void sendRead({required int peerId, required int goodsId}) {
    _client?.send(
      destination: '/app/read',
      body: jsonEncode({'peerId': peerId, 'goodsId': goodsId}),
    );
  }

  /// 断开连接（登出时调用）。
  void disconnect() {
    _client?.deactivate();
    _client = null;
    _connected = false;
    _hadConnectedBefore = false;
  }

  String _genClientMsgId() {
    final rand = Random().nextInt(1 << 32).toRadixString(16);
    return '${DateTime.now().microsecondsSinceEpoch.toRadixString(16)}-$rand';
  }
}

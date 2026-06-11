class AdminInfo {
  final int userId;
  final String nickname;
  final String? avatar;

  AdminInfo({
    required this.userId,
    required this.nickname,
    this.avatar,
  });

  factory AdminInfo.fromJson(Map<String, dynamic> json) {
    return AdminInfo(
      userId: json['userId'] is int ? json['userId'] : 0,
      nickname: json['nickname'] ?? '管理员',
      avatar: json['avatar'],
    );
  }
}

class ConversationListResult {
  final List<AppConversationVo> rows;
  final int total;
  ConversationListResult({required this.rows, this.total = 0});
}

class AppConversationVo {
  final int peerId;
  final String peerNickname;
  final String? peerAvatar;
  final int goodsId;
  final String goodsTitle;
  final String? goodsCoverImage;
  final String? goodsStatus;
  final String? lastContent;
  final int? lastSenderId;
  final String? lastTime;
  final int unreadCount;

  final int? orderId;

  AppConversationVo({
    required this.peerId,
    required this.peerNickname,
    this.peerAvatar,
    required this.goodsId,
    required this.goodsTitle,
    this.goodsCoverImage,
    this.goodsStatus,
    this.lastContent,
    this.lastSenderId,
    this.lastTime,
    this.unreadCount = 0,
    this.orderId,
  });

  factory AppConversationVo.fromJson(Map<String, dynamic> json) {
    return AppConversationVo(
      peerId: json['peerId'] is int ? json['peerId'] : 0,
      peerNickname: json['peerNickname'] ?? '',
      peerAvatar: json['peerAvatar'],
      goodsId: json['goodsId'] is int ? json['goodsId'] : 0,
      goodsTitle: json['goodsTitle'] ?? '',
      goodsCoverImage: json['goodsCoverImage'],
      goodsStatus: json['goodsStatus'],
      lastContent: json['lastContent'],
      lastSenderId: json['lastSenderId'] is int ? json['lastSenderId'] : null,
      lastTime: json['lastTime'],
      unreadCount: json['unreadCount'] is int ? json['unreadCount'] : 0,
      orderId: json['orderId'] is int ? json['orderId'] : null,
    );
  }
}

class MessageListResult {
  final List<AppMessageVo> rows;
  final int total;
  MessageListResult({required this.rows, this.total = 0});
}

class AppMessageVo {
  final int messageId;
  final int senderId;
  final int receiverId;
  final int? goodsId;
  final String content;
  final String? readStatus;
  final String? createTime;
  final bool mine;
  final bool? peerOnline;

  /// 客户端幂等键。乐观上屏时本地生成，收到服务端 ack 后据此回填真实 messageId。
  final String? clientMsgId;

  /// 是否仍在发送中（乐观气泡未收到 ack）。仅本地态，不来自后端。
  final bool pending;

  AppMessageVo({
    required this.messageId,
    required this.senderId,
    required this.receiverId,
    this.goodsId,
    required this.content,
    this.readStatus,
    this.createTime,
    this.mine = false,
    this.peerOnline,
    this.clientMsgId,
    this.pending = false,
  });

  factory AppMessageVo.fromJson(Map<String, dynamic> json) {
    return AppMessageVo(
      messageId: json['messageId'] is int ? json['messageId'] : 0,
      senderId: json['senderId'] is int ? json['senderId'] : 0,
      receiverId: json['receiverId'] is int ? json['receiverId'] : 0,
      goodsId: json['goodsId'] is int ? json['goodsId'] : null,
      content: json['content'] ?? '',
      readStatus: json['readStatus'],
      createTime: json['createTime'],
      mine: json['mine'] ?? false,
      peerOnline: json['peerOnline'] is bool ? json['peerOnline'] : null,
      clientMsgId: json['clientMsgId'],
    );
  }

  AppMessageVo copyWith({
    int? messageId,
    String? createTime,
    String? readStatus,
    bool? pending,
  }) {
    return AppMessageVo(
      messageId: messageId ?? this.messageId,
      senderId: senderId,
      receiverId: receiverId,
      goodsId: goodsId,
      content: content,
      readStatus: readStatus ?? this.readStatus,
      createTime: createTime ?? this.createTime,
      mine: mine,
      peerOnline: peerOnline,
      clientMsgId: clientMsgId,
      pending: pending ?? this.pending,
    );
  }
}

/// 服务端送达回执：clientMsgId → 真实 messageId（乐观气泡回填用）。
class ChatAck {
  final String? clientMsgId;
  final int messageId;
  final String? createTime;

  ChatAck({this.clientMsgId, required this.messageId, this.createTime});

  factory ChatAck.fromJson(Map<String, dynamic> json) {
    return ChatAck(
      clientMsgId: json['clientMsgId'],
      messageId: json['messageId'] is int ? json['messageId'] : 0,
      createTime: json['createTime'],
    );
  }
}

/// 已读回执：对方读了我发的某会话消息。
class ReadReceipt {
  final int readerId;
  final int goodsId;

  ReadReceipt({required this.readerId, required this.goodsId});

  factory ReadReceipt.fromJson(Map<String, dynamic> json) {
    return ReadReceipt(
      readerId: json['readerId'] is int ? json['readerId'] : 0,
      goodsId: json['goodsId'] is int ? json['goodsId'] : 0,
    );
  }
}

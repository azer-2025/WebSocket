# WebSocket 项目方法详解指南

本指南将详细介绍项目中每个重要方法的作用、使用方式以及它们在整个系统中的体现位置，帮助初学者快速掌握 WebSocket 项目的核心要点。

## 目录

- [后端方法详解](#后端方法详解)
  - [WebSocket 配置方法](#websocket-配置方法)
  - [消息处理方法](#消息处理方法)
  - [实体类和枚举](#实体类和枚举)
- [前端方法详解](#前端方法详解)
  - [连接管理方法](#连接管理方法)
  - [消息处理方法](#消息处理方法-1)
  - [UI 辅助方法](#ui-辅助方法)

## 后端方法详解

### WebSocket 配置方法

#### `registerStompEndpoints` 方法

**作用**：注册 STOMP 端点，供前端连接 WebSocket 服务。

**定义位置**：[WebSocketConfig.java](src/main/java/com/azer/websocketdemo/config/WebSocketConfig.java)

```java
@Override
public void registerStompEndpoints(StompEndpointRegistry registry) {
    registry.addEndpoint("/ws-chat")
            .setAllowedOriginPatterns("*")
            .withSockJS(); // 兼容不支持WebSocket的浏览器
}
```

**参数说明**：
- `"/ws-chat"`：WebSocket 连接端点路径，前端需要连接此路径
- `setAllowedOriginPatterns("*")`：允许跨域访问，解决前后端分离的跨域问题
- `withSockJS()`：启用 SockJS 支持，为不支持 WebSocket 的浏览器提供备选方案

**体现位置**：
前端通过 `new SockJS('http://localhost:8080/ws-chat')` 连接到此端点。

#### `configureMessageBroker` 方法

**作用**：配置消息代理，定义消息路由规则。

**定义位置**：[WebSocketConfig.java](src/main/java/com/azer/websocketdemo/config/WebSocketConfig.java)

```java
@Override
public void configureMessageBroker(MessageBrokerRegistry registry) {
    // 创建并配置TaskScheduler用于心跳检测
    ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
    scheduler.initialize();

    // 启用心跳检测，设置写入心跳时间为25秒，读取心跳时间为25秒
    registry.enableSimpleBroker("/topic")
            .setHeartbeatValue(new long[]{5000, 5000})
            .setTaskScheduler(scheduler); // 设置TaskScheduler
    registry.setApplicationDestinationPrefixes("/app"); // 客户端发送消息前缀
    registry.setUserDestinationPrefix("/user"); // 用户特定目的地前缀
}
```

**参数说明**：
- `enableSimpleBroker("/topic")`：启用简单的消息代理，处理以 "/topic" 开头的目标
- `setHeartbeatValue(new long[]{5000, 5000})`：设置心跳检测，每 5 秒发送一次心跳包
- `setApplicationDestinationPrefixes("/app")`：设置应用程序目标前缀，客户端发送的消息需以 "/app" 开头
- `setUserDestinationPrefix("/user")`：设置用户特定目标前缀

**体现位置**：
1. 前端发送消息到 `/app/chat.send`，由 [@MessageMapping("/chat.send")](src/main/java/com/azer/websocketdemo/controller/ChatController.java#L25-L31) 处理
2. 后端通过 [/topic/public](src/main/java/com/azer/websocketdemo/controller/ChatController.java#L26-L31) 广播消息，前端订阅此主题

### 消息处理方法

#### `send` 方法

**作用**：处理用户发送的聊天消息。

**定义位置**：[ChatController.java](src/main/java/com/azer/websocketdemo/controller/ChatController.java)

```java
@MessageMapping("/chat.send")
@SendTo("/topic/public")
public Message send(@Payload Message msg) {
    msg.setType(MessageType.CHAT.name());
    msg.setCreateTime(LocalDateTime.now());
    messageService.save(msg);
    return msg;
}
```

**注解说明**：
- [@MessageMapping("/chat.send")](file:///E:/ai-agent/websocket-demo/src/main/java/com/azer/websocketdemo/controller/ChatController.java#L25-L26)：映射前端发送到 `/app/chat.send` 的消息
- [@SendTo("/topic/public")](file:///E:/ai-agent/websocket-demo/src/main/java/com/azer/websocketdemo/controller/ChatController.java#L26-L27)：将返回值广播到 `/topic/public` 主题
- [@Payload](file:///E:/ai-agent/websocket-demo/src/main/java/com/azer/websocketdemo/controller/ChatController.java#L27-L27)：提取消息体并转换为 [Message](file:///E:/ai-agent/websocket-demo/src/main/java/com/azer/websocketdemo/entity/Message.java#L11-L11) 对象

**处理流程**：
1. 设置消息类型为 CHAT
2. 设置创建时间
3. 保存消息到数据库
4. 返回消息对象并广播给所有订阅者

**体现位置**：
前端通过 `stompClient.publish({destination: '/app/chat.send'})` 发送消息触发此方法。

#### `join` 方法

**作用**：处理用户加入聊天室的通知。

**定义位置**：[ChatController.java](src/main/java/com/azer/websocketdemo/controller/ChatController.java)

```java
@MessageMapping("/chat.join")
@SendTo("/topic/public")
public Message join(@Payload Message msg, SimpMessageHeaderAccessor headerAccessor) {
    // 将用户名存储在WebSocket会话属性中
    headerAccessor.getSessionAttributes().put("username", msg.getSender());
    msg.setType(MessageType.JOIN.name());
    msg.setContent(msg.getSender() + " 加入了聊天室");
    msg.setCreateTime(LocalDateTime.now());
    messageService.save(msg);
    return msg;
}
```

**特殊参数**：
- [SimpMessageHeaderAccessor](file:///E:/ai-agent/websocket-demo/src/main/java/com/azer/websocketdemo/controller/ChatController.java#L35-L35)：用于访问和修改 WebSocket 会话属性

**处理流程**：
1. 将用户名存入会话属性，便于后续使用
2. 设置消息类型为 JOIN
3. 设置欢迎消息内容
4. 设置创建时间
5. 保存消息到数据库
6. 返回消息对象并广播给所有订阅者

**体现位置**：
前端连接成功后通过 `stompClient.publish({destination: '/app/chat.join'})` 发送加入消息触发此方法。

#### `leave` 方法

**作用**：处理用户离开聊天室的通知。

**定义位置**：[ChatController.java](src/main/java/com/azer/websocketdemo/controller/ChatController.java)

```java
@MessageMapping("/chat.leave")
@SendTo("/topic/public")
public Message leave(@Payload Message msg) {
    msg.setType(MessageType.LEAVE.name());
    msg.setContent(msg.getSender() + " 离开了聊天室");
    msg.setCreateTime(LocalDateTime.now());
    messageService.save(msg);
    return msg;
}
```

**处理流程**：
1. 设置消息类型为 LEAVE
2. 设置告别消息内容
3. 设置创建时间
4. 保存消息到数据库
5. 返回消息对象并广播给所有订阅者

**体现位置**：
前端点击"离开"按钮时通过 `stompClient.publish({destination: '/app/chat.leave'})` 发送离开消息触发此方法。

#### `history` 方法

**作用**：获取历史聊天记录。

**定义位置**：[ChatController.java](src/main/java/com/azer/websocketdemo/controller/ChatController.java)

```java
@MessageMapping("/chat.history")
@SendTo("/topic/public")
public List<Message> history() {
    // 获取最近的50条消息作为历史记录
    return messageService.list().stream().skip(Math.max(0, messageService.count() - 50)).toList();
}
```

**处理流程**：
1. 从数据库查询所有消息
2. 仅保留最近的 50 条消息
3. 返回消息列表并广播给请求者

**体现位置**：
前端连接成功后通过 `stompClient.publish({destination: '/app/chat.history'})` 请求历史消息触发此方法。

### 实体类和枚举

#### Message 类

**作用**：表示聊天消息的数据模型。

**定义位置**：[Message.java](src/main/java/com/azer/websocketdemo/entity/Message.java)

```java
@Data
@TableName("message")
public class Message {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String sender; // 发送者
    
    private String content; // 内容
    
    private String type; // JOIN / CHAT / LEAVE
    
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime; // 创建时间
}
```

**字段说明**：
- `id`：消息唯一标识符，自动生成
- `sender`：消息发送者用户名
- `content`：消息内容
- `type`：消息类型（JOIN/CHAT/LEAVE）
- `createTime`：消息创建时间，插入时自动填充

**体现位置**：
在所有消息处理方法中使用，用于封装消息数据。

#### MessageType 枚举

**作用**：定义消息类型的枚举值。

**定义位置**：[MessageType.java](src/main/java/com/azer/websocketdemo/enums/MessageType.java)

```java
public enum MessageType {
    CHAT,           // 聊天消息
    JOIN,           // 用户加入
    LEAVE           // 用户离开
}
```

**体现位置**：
在消息处理方法中通过 `msg.setType(MessageType.CHAT.name())` 等方式设置消息类型。

## 前端方法详解

### 连接管理方法

#### `connect` 方法

**作用**：建立与后端 WebSocket 服务的连接。

**定义位置**：[App.vue](websocketdemo/src/App.vue)

```javascript
const connect = () => {
  connectionStatus.value = '正在连接...'
  
  const socket = new SockJS('http://localhost:8080/ws-chat')
  stompClient = new Client({
    webSocketFactory: () => socket,
    reconnectDelay: 5000,
    heartbeatIncoming: 5000,
    heartbeatOutgoing: 5000,
    // ... 其他配置
  })
  
  stompClient.activate()
}
```

**配置说明**：
- `webSocketFactory`：使用 SockJS 创建 WebSocket 连接
- `reconnectDelay`：断线重连延迟 5 秒
- `heartbeatIncoming/Outgoing`：心跳检测每 5 秒一次

**体现位置**：
用户输入用户名并点击"加入聊天"按钮时调用此方法。

#### `handleReconnect` 方法

**作用**：处理断线重连逻辑。

**定义位置**：[App.vue](websocketdemo/src/App.vue)

```javascript
const handleReconnect = () => {
  if (reconnectAttempts < maxReconnectAttempts) {
    reconnectAttempts++
    connectionStatus.value = `连接已断开，第${reconnectAttempts}次尝试重连...`
    
    // 使用setTimeout确保在指定延迟后重连
    setTimeout(() => {
      if (username.value && !connected.value) {
        connect()
      }
    }, 5000)
  } else {
    connectionStatus.value = '连接失败，请刷新页面重试'
    reconnectAttempts = 0
  }
}
```

**处理流程**：
1. 检查是否超过最大重连次数
2. 更新重连尝试计数和状态提示
3. 延迟 5 秒后尝试重新连接
4. 超过最大次数则提示用户手动刷新

**体现位置**：
WebSocket 连接意外断开时通过 `onWebSocketClose` 回调触发。

### 消息处理方法

#### `sendMessage` 方法

**作用**：发送聊天消息到后端。

**定义位置**：[App.vue](websocketdemo/src/App.vue)

```javascript
const sendMessage = () => {
  if (!newMessage.value.trim() || !stompClient) return

  const chatMessage = {
    sender: username.value,
    content: newMessage.value.trim(),
    type: 'CHAT'
  }

  stompClient.publish({
    destination: '/app/chat.send',
    body: JSON.stringify(chatMessage)
  })

  newMessage.value = ''
}
```

**处理流程**：
1. 检查消息内容是否为空
2. 构造消息对象
3. 通过 STOMP 客户端发布到 `/app/chat.send`
4. 清空输入框

**体现位置**：
用户在输入框按回车或点击"发送"按钮时调用。

#### `requestHistory` 方法

**作用**：向前端请求历史聊天记录。

**定义位置**：[App.vue](websocketdemo/src/App.vue)

```javascript
const requestHistory = () => {
  if (stompClient && stompClient.connected) {
    stompClient.publish({
      destination: '/app/chat.history',
      body: JSON.stringify({})
    })
  }
}
```

**处理流程**：
1. 检查 STOMP 客户端是否已连接
2. 发布空消息到 `/app/chat.history`

**体现位置**：
WebSocket 连接成功后自动调用，获取历史消息。

### UI 辅助方法

#### `getMessageClass` 方法

**作用**：根据消息类型返回相应的 CSS 类名。

**定义位置**：[App.vue](websocketdemo/src/App.vue)

```javascript
const getMessageClass = (message) => {
  if (message.type === 'JOIN') {
    return 'join-message'
  } else if (message.type === 'LEAVE') {
    return 'leave-message'
  } else {
    return message.sender === username.value ? 'my-message' : 'other-message'
  }
}
```

**处理逻辑**：
- JOIN 类型消息：返回 `join-message` 样式
- LEAVE 类型消息：返回 `leave-message` 样式
- CHAT 类型消息：根据发送者判断是我方还是对方消息

**体现位置**：
在消息列表渲染时通过 `:class="['message', getMessageClass(message)]"` 应用样式。

#### `formatTime` 方法

**作用**：格式化消息时间显示。

**定义位置**：[App.vue](websocketdemo/src/App.vue)

```javascript
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}
```

**处理流程**：
1. 检查时间字符串是否存在
2. 创建 Date 对象
3. 格式化为中文时间格式（HH:mm）

**体现位置**：
在每条消息下方通过 `{{ formatTime(message.createTime) }}` 显示时间。

---

本指南详细解释了项目中各个关键方法的作用和实现原理，希望能帮助您更好地理解和使用这个 WebSocket 聊天项目。如果您还有其他问题，请随时提问！
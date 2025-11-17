<template>
  <div id="app">
    <el-container class="main-container">
      <el-header class="chat-header">
        <div class="header-content">
          <div class="logo">
            <i class="el-icon-chat-dot-round"></i>
            <h1>WebSocket 实时聊天室</h1>
          </div>
          <div class="header-info">
            <span v-if="connected" class="status-indicator online"></span>
            <span v-if="connected">在线</span>
            <span v-else class="status-indicator offline"></span>
            <span v-if="!connected">离线</span>
            <span v-if="connected" class="user-count"> | 用户数: {{ onlineUsers.length }}</span>
          </div>
        </div>
      </el-header>

      <el-main class="chat-main">
        <!-- 登录区域 -->
        <div v-if="!username" class="login-section">
          <div class="login-box">
            <div class="login-title">
              <div class="avatar-placeholder">
                <i class="el-icon-user-solid"></i>
              </div>
              <h2>欢迎回来</h2>
              <p>请输入您的用户名加入聊天</p>
            </div>
            <el-form @submit.prevent="joinChat" class="login-form">
              <el-form-item>
                <el-input v-model="inputUsername" placeholder="请输入用户名" @keyup.enter="joinChat" clearable size="large"
                  prefix-icon="el-icon-user" class="username-input" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="joinChat" class="login-btn" size="large" native-type="submit"
                  :loading="connecting">
                  {{ connecting ? '连接中...' : '加入聊天室' }}
                </el-button>
              </el-form-item>

              <el-form-item v-if="savedUsername">
                <el-button @click="restoreSession" type="success" plain class="restore-btn" size="large"
                  icon="el-icon-refresh">
                  恢复会话 ({{ savedUsername }})
                </el-button>
              </el-form-item>
            </el-form>
          </div>
        </div>

        <!-- 聊天主区域 -->
        <div v-else class="chat-section">
          <div class="connection-status" v-if="connectionStatus">
            <el-alert :title="connectionStatus" type="warning" show-icon :closable="false" />
          </div>

          <el-row :gutter="20" class="chat-content">
            <!-- 消息展示区 -->
            <el-col :span="18" class="messages-column">
              <el-card class="messages-card" shadow="never">
                <template #header>
                  <div class="messages-header">
                    <span>聊天记录</span>
                    <el-tag type="info" size="small">{{ messages.length }} 条消息</el-tag>
                  </div>
                </template>
                <div ref="messagesContainer" class="messages-container">
                  <div class="welcome-message" v-if="messages.length === 0">
                    <div class="welcome-content">
                      <i class="el-icon-chat-line-round welcome-icon"></i>
                      <h3>欢迎来到聊天室！</h3>
                      <p>开始发送消息与其他用户交流吧</p>
                    </div>
                  </div>

                  <div v-for="(message, index) in messages" :key="index"
                    :class="['message-item', getMessageClass(message)]">
                    <div class="message-avatar">
                      <i :class="getMessageIcon(message)"></i>
                    </div>
                    <div class="message-content-wrapper">
                      <div class="message-header">
                        <span class="message-sender">{{ message.sender }}</span>
                        <span class="message-timestamp">{{ formatTime(message.createTime) }}</span>
                      </div>
                      <div class="message-content">
                        <div class="message-text">{{ message.content }}</div>
                      </div>
                    </div>
                  </div>
                </div>
              </el-card>

              <!-- 输入区域 -->
              <div class="input-section">
                <el-input v-model="newMessage" placeholder="输入消息内容，按回车发送" @keyup.enter="sendMessage"
                  :disabled="!connected" size="large" class="message-input" />
                <el-button @click="sendMessage" :disabled="!connected || !newMessage.trim()" type="primary" size="large"
                  :icon="Position" class="send-btn">
                  发送
                </el-button>
                <el-button @click="leaveChat" type="danger" size="large" :icon="SwitchButton" plain>
                  离开
                </el-button>
              </div>
            </el-col>

            <!-- 用户列表和信息区 -->
            <el-col :span="6" class="users-column">
              <el-card class="users-card" shadow="never">
                <template #header>
                  <div class="card-header">
                    <h3>在线用户</h3>
                    <el-badge :value="onlineUsers.length" type="primary" />
                  </div>
                </template>
                <div class="users-container">
                  <ul class="users-list">
                    <li v-for="user in onlineUsers" :key="user" class="user-item"
                      :class="{ 'current-user': user === username }">
                      <el-tag :type="user === username ? 'primary' : 'success'" size="small" effect="dark">
                        <i :class="user === username ? 'el-icon-user' : 'el-icon-user-solid'"></i>
                        {{ user }}
                        <i v-if="user === username" class="el-icon-star-on current-user-icon"></i>
                      </el-tag>
                    </li>
                  </ul>
                </div>
              </el-card>

              <el-card class="info-card" shadow="never">
                <template #header>
                  <div class="card-header">
                    <h3>聊天信息</h3>
                  </div>
                </template>
                <div class="info-content">
                  <div class="info-item">
                    <span class="info-label">当前用户:</span>
                    <span class="info-value">{{ username }}</span>
                  </div>
                  <div class="info-item">
                    <span class="info-label">消息总数:</span>
                    <span class="info-value">{{ messages.length }}</span>
                  </div>
                  <div class="info-item">
                    <span class="info-label">连接状态:</span>
                    <span :class="[
                      'status-indicator',
                      connected ? 'status-connected' : 'status-disconnected'
                    ]">
                      {{ connected ? '已连接' : '未连接' }}
                    </span>
                  </div>
                </div>
              </el-card>

              <el-card class="actions-card" shadow="never">
                <template #header>
                  <div class="card-header">
                    <h3>快捷操作</h3>
                  </div>
                </template>
                <div class="actions-content">
                  <el-button @click="clearMessages" type="warning" size="small" plain :icon="Delete" class="action-btn">
                    清空消息
                  </el-button>
                  <el-button @click="exportChatLog" type="info" size="small" plain :icon="Download" class="action-btn">
                    导出聊天记录
                  </el-button>
                </div>
              </el-card>
            </el-col>
          </el-row>
        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, nextTick } from 'vue'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs.min.js'
//ElMessageBox
import { ElMessageBox } from 'element-plus'
import { Delete, Download, Position, SwitchButton } from '@element-plus/icons-vue'
// 响应式数据
const username = ref('')
const inputUsername = ref('')
const newMessage = ref('')
const messages = ref([])
const connected = ref(false)
const connecting = ref(false) // 正在连接状态
const savedUsername = ref('') // 保存的用户名
const connectionStatus = ref('') // 连接状态提示
const messagesContainer = ref(null) // 消息容器引用
const onlineUsers = ref([]) // 在线用户列表

let stompClient = null
let reconnectAttempts = 0
const maxReconnectAttempts = 5 // 最大重连尝试次数

// 页面加载时检查是否有保存的用户名
onMounted(() => {
  // 从本地存储中获取保存的用户名
  const storedUsername = localStorage.getItem('chatUsername')
  if (storedUsername) {
    savedUsername.value = storedUsername
  }
})

// 滚动到底部
const scrollToBottom = () => {
  nextTick(() => {
    if (messagesContainer.value) {
      messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
    }
  })
}

// 恢复会话
const restoreSession = () => {
  if (savedUsername.value) {
    username.value = savedUsername.value
    connect()
  }
}

// 加入聊天
const joinChat = () => {
  if (!inputUsername.value.trim()) {
    // 使用 Element Plus 的消息提示
    ElMessage.warning('请输入用户名')
    return
  }

  username.value = inputUsername.value.trim()
  // 保存用户名到本地存储
  localStorage.setItem('chatUsername', username.value)
  connect()
}

// 连接到WebSocket服务器
const connect = () => {
  connectionStatus.value = '正在连接...'
  connecting.value = true

  const socket = new SockJS('http://localhost:8080/ws-chat')
  stompClient = new Client({
    webSocketFactory: () => socket,
    reconnectDelay: 5000,
    heartbeatIncoming: 5000,
    heartbeatOutgoing: 5000,
    debug: (str) => {
      console.log(str)
    },
    onConnect: () => {
      connected.value = true
      connecting.value = false
      reconnectAttempts = 0 // 重置重连计数
      connectionStatus.value = ''
      console.log('Connected: ' + username.value)

      // 订阅公共聊天频道
      stompClient.subscribe('/topic/public', (payload) => {
        const message = JSON.parse(payload.body)
        // 检查是否是历史消息请求的响应
        if (Array.isArray(message)) {
          // 这是历史消息列表，替换当前消息列表
          messages.value = message
        } else {
          // 这是单个消息，添加到消息列表
          messages.value.push(message)
          scrollToBottom()
        }
      })

      // 订阅在线用户列表
      stompClient.subscribe('/topic/users', (payload) => {
        const users = JSON.parse(payload.body)
        onlineUsers.value = users
      })

      // 发送加入消息
      const joinMessage = {
        sender: username.value,
        content: '',
        type: 'JOIN'
      }

      stompClient.publish({
        destination: '/app/chat.join',
        body: JSON.stringify(joinMessage)
      })

      // 请求历史消息
      requestHistory()
    },

    onDisconnect: () => {
      connected.value = false
      connecting.value = false
      console.log('Disconnected')
    },

    onStompError: (frame) => {
      console.error('Broker reported error: ' + frame.headers['message'])
      console.error('Additional details: ' + frame.body)
      connecting.value = false
    },

    // 处理WebSocket连接错误
    onWebSocketError: (event) => {
      console.error('WebSocket error:', event)
      connectionStatus.value = '连接出错，正在尝试重新连接...'
      connecting.value = false
    },

    // 处理WebSocket关闭事件
    onWebSocketClose: (event) => {
      console.log('WebSocket closed:', event)
      connected.value = false
      connecting.value = false

      // 如果不是主动断开连接，则尝试重连
      if (username.value) {
        handleReconnect()
      }
    }
  })

  stompClient.activate()
}

// 处理重连逻辑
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

// 请求历史消息
const requestHistory = () => {
  if (stompClient && stompClient.connected) {
    stompClient.publish({
      destination: '/app/chat.history',
      body: JSON.stringify({})
    })
  }
}

// 发送消息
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

// 离开聊天
const leaveChat = () => {
  if (stompClient) {
    const leaveMessage = {
      sender: username.value,
      content: '',
      type: 'LEAVE'
    }

    stompClient.publish({
      destination: '/app/chat.leave',
      body: JSON.stringify(leaveMessage)
    })

    stompClient.deactivate()
  }

  // 清除本地存储的用户名
  localStorage.removeItem('chatUsername')
  username.value = ''
  inputUsername.value = ''
  messages.value = []
  onlineUsers.value = []
  connected.value = false
  reconnectAttempts = 0
  connectionStatus.value = ''
}

// 清空消息
const clearMessages = () => {
  ElMessageBox.confirm(
    '确定要清空所有聊天记录吗？此操作不可恢复。',
    '确认清空',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    }
  ).then(() => {
    messages.value = []
    ElMessage.success('聊天记录已清空')
  }).catch(() => {
    // 用户取消操作
  })
}

// 导出聊天记录
const exportChatLog = () => {
  if (messages.value.length === 0) {
    ElMessage.info('暂无聊天记录可导出')
    return
  }

  let logContent = '聊天记录导出\\n\\n'
  messages.value.forEach((msg, index) => {
    const time = formatTime(msg.createTime)
    logContent += `[${time}] ${msg.sender}: ${msg.content}\\n`
  })

  const blob = new Blob([logContent], { type: 'text/plain;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `聊天记录_${new Date().toLocaleDateString()}.txt`
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  URL.revokeObjectURL(url)

  ElMessage.success('聊天记录已导出')
}

// 根据消息类型获取CSS类
const getMessageClass = (message) => {
  if (message.type === 'JOIN') {
    return 'join-message'
  } else if (message.type === 'LEAVE') {
    return 'leave-message'
  } else {
    return message.sender === username.value ? 'my-message' : 'other-message'
  }
}

// 根据消息类型获取图标
const getMessageIcon = (message) => {
  if (message.type === 'JOIN') {
    return 'el-icon-circle-plus'
  } else if (message.type === 'LEAVE') {
    return 'el-icon-remove'
  } else {
    return message.sender === username.value ? 'el-icon-user' : 'el-icon-user-solid'
  }
}

// 格式化时间显示
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

// 组件卸载时断开连接
onUnmounted(() => {
  if (stompClient && stompClient.connected) {
    stompClient.deactivate()
  }
})
</script>

<style scoped>
#app {
  height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
}

.main-container {
  height: 100%;
  background: transparent;
}

.chat-header {
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  color: white;
  padding: 0 30px;
  box-shadow: 0 2px 20px rgba(0, 0, 0, 0.1);
  border: none;
  height: 70px !important;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}

.logo {
  display: flex;
  align-items: center;
  gap: 15px;
}

.logo i {
  font-size: 24px;
  color: #409EFF;
}

.header-content h1 {
  margin: 0;
  font-size: 1.8rem;
  font-weight: 500;
  background: linear-gradient(to right, #409EFF, #64b5f6);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.header-info {
  display: flex;
  align-items: center;
  font-size: 1rem;
  background: rgba(255, 255, 255, 0.15);
  padding: 8px 15px;
  border-radius: 20px;
}

.status-indicator {
  display: inline-block;
  height: 10px;
  border-radius: 50%;
}

.online {
  background-color: #67c23a;
  box-shadow: 0 0 8px #67c23a;
}

.offline {
  background-color: #f56c6c;
}

.user-count {
  margin-left: 10px;
}

.chat-main {
  padding: 20px;
  height: calc(100% - 70px);
}

.login-section {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
}

.login-box {
  width: 450px;
  padding: 40px 30px;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 15px;
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.2);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.18);
}

.login-title {
  text-align: center;
  margin-bottom: 30px;
}

.avatar-placeholder {
  width: 80px;
  height: 80px;
  margin: 0 auto 15px;
  background: linear-gradient(135deg, #409EFF, #64b5f6);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 36px;
}

.login-title h2 {
  margin: 0 0 10px 0;
  color: #333;
  font-size: 1.8rem;
}

.login-title p {
  margin: 0;
  color: #666;
  font-size: 1rem;
}

.login-form {
  margin-top: 30px;
}

.username-input :deep(.el-input__wrapper) {
  border-radius: 30px;
}

.login-btn,
.restore-btn {
  width: 100%;
  border-radius: 30px;
  margin-top: 15px;
}

.chat-section {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.chat-content {
  flex: 1;
  height: 100%;
}

.messages-column {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.messages-card {
  flex: 1;
  margin-bottom: 20px;
  border-radius: 15px;
  border: none;
  box-shadow: 0 5px 20px rgba(0, 0, 0, 0.1);
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
}

.messages-card :deep(.el-card__header) {
  border-bottom: 1px solid #eee;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 15px 15px 0 0 !important;
}

.messages-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.messages-container {
  height: calc(100vh - 320px);
  overflow-y: auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  background: transparent;
}

.welcome-message {
  display: flex;
  justify-content: center;
  align-items: center;
  flex: 1;
}

.welcome-content {
  text-align: center;
  color: #909399;
}

.welcome-icon {
  font-size: 48px;
  margin-bottom: 20px;
  color: #409EFF;
}

.welcome-content h3 {
  margin: 0 0 10px 0;
  color: #606266;
}

.message-item {
  display: flex;
  margin-bottom: 20px;
  animation: fadeIn 0.3s ease-in;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #409EFF, #64b5f6);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 16px;
  margin-right: 12px;
  flex-shrink: 0;
}

.my-message .message-avatar {
  background: linear-gradient(135deg, #67C23A, #95d475);
  order: 1;
  margin-right: 0;
  margin-left: 12px;
}

.el-button+.el-button {
  margin-left: 0 !important;
}


.message-content-wrapper {
  max-width: 70%;
}

.my-message .message-content-wrapper {
  margin-left: auto;
  order: 0;
}

.message-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 5px;
  font-size: 0.9rem;
}

.message-sender {
  font-weight: 600;
  color: #409EFF;
}

.my-message .message-sender {
  color: #67C23A;
}

.message-timestamp {
  color: #909399;
  font-size: 0.8rem;
}

.message-content {
  padding: 12px 16px;
  border-radius: 18px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.05);
}

.other-message .message-content {
  background-color: #ffffff;
  border: 1px solid #ebeef5;
  border-top-left-radius: 4px;
}

.my-message .message-content {
  background-color: #ecf5ff;
  border: 1px solid #ebeef5;
  border-top-right-radius: 4px;
}

.join-message,
.leave-message {
  text-align: center;
  background-color: transparent;
  font-style: italic;
  color: #909399;
  margin: 10px 0;
  justify-content: center;
}

.join-message .message-content,
.leave-message .message-content {
  background-color: #f4f4f5;
  color: #909399;
  font-size: 0.9rem;
  padding: 8px 15px;
  border-radius: 15px;
  display: inline-block;
  border: none;
}

.join-message .message-avatar,
.leave-message .message-avatar {
  background: linear-gradient(135deg, #909399, #c0c4cc);
}

.input-section {
  display: flex;
  gap: 10px;
  background: rgba(255, 255, 255, 0.6);
  padding: 15px;
  border-radius: 15px;
  backdrop-filter: blur(10px);
}

.message-input :deep(.el-input__wrapper) {
  border-radius: 30px;
}

.send-btn {
  border-radius: 30px;
}

.users-column {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.users-card,
.info-card,
.actions-card {
  border-radius: 15px;
  border: none;
  box-shadow: 0 5px 20px rgba(0, 0, 0, 0.1);
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
}

.users-card :deep(.el-card__header),
.info-card :deep(.el-card__header),
.actions-card :deep(.el-card__header) {
  border-bottom: 1px solid #eee;
  background: rgba(255, 255, 255, 0.6);
  border-radius: 15px 15px 0 0 !important;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0;
}

.card-header h3 {
  margin: 0;
  color: #333;
  font-size: 1.1rem;
}

.users-container {
  height: 200px;
  overflow-y: auto;
}

.users-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.user-item {
  margin-bottom: 10px;
  display: inline-block;
  margin-right: 10px;
}

.current-user .el-tag {
  position: relative;
}

.current-user-icon {
  margin-left: 5px;
  color: #ffd700;
}

.info-content {
  padding: 10px 0;
}

.info-item {
  display: flex;
  justify-content: space-between;
  margin-bottom: 12px;
  font-size: 0.95rem;
  overflow: hidden;
}

.info-item:last-child {
  margin-bottom: 0;
}

.info-label {
  color: #666;
}

.info-value {
  color: #333;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.status-connected {
  color: #67C23A;
  font-weight: bold;
}

.status-disconnected {
  color: #F56C6C;
  font-weight: bold;
}

.actions-content {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.action-btn {
  border-radius: 8px;
}

/* 动画效果 */
@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }

  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .users-column {
    width: 100%;
  }

  .messages-column {
    width: 100%;
  }

  .el-col {
    width: 100%;
  }
}

@media (max-width: 768px) {
  .chat-header {
    padding: 0 15px;
  }

  .header-content h1 {
    font-size: 1.4rem;
  }

  .login-box {
    width: 90%;
    padding: 30px 20px;
  }

  .input-section {
    flex-direction: column;
  }

  .message-content-wrapper {
    max-width: 85%;
  }
}

@media (max-width: 480px) {
  .chat-main {
    padding: 10px;
  }

  .messages-container {
    padding: 10px;
  }

  .message-content-wrapper {
    max-width: 80%;
  }
}
</style>
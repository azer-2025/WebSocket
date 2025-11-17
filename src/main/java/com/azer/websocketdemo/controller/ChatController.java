package com.azer.websocketdemo.controller;

import com.azer.websocketdemo.entity.Message;
import com.azer.websocketdemo.enums.MessageType;
import com.azer.websocketdemo.service.MessageService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Controller
public class ChatController {

    @Resource
    private MessageService messageService;

    // 使用线程安全的集合来存储在线用户名
    // Map<用户名, Set<会话ID>> 用于跟踪每个用户的多个会话
    private final Map<String, Set<String>> userSessions = new ConcurrentHashMap<>();


    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // 发送消息
    @MessageMapping("/chat.send")
    @SendTo("/topic/public")
    public Message send(@Payload Message msg) {
        msg.setType(MessageType.CHAT.name());
        msg.setCreateTime(LocalDateTime.now());
        messageService.save(msg);
        return msg;
    }

    // 用户加入
    @MessageMapping("/chat.join")
    @SendTo("/topic/public")
    public Message join(@Payload Message msg, SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        String username = msg.getSender();

        // 将用户名和会话ID存储在WebSocket会话属性中
        headerAccessor.getSessionAttributes().put("username", username);

        // 添加会话到用户会话映射
        userSessions.computeIfAbsent(username, k -> new CopyOnWriteArraySet<>()).add(sessionId);

        // 只有当这是用户第一个会话时才发送加入消息
        if (userSessions.get(username).size() == 1) {
            // 广播更新后的在线用户列表
            messagingTemplate.convertAndSend("/topic/users", userSessions.keySet());

            msg.setType(MessageType.JOIN.name());
            msg.setContent(username + " 加入了聊天室");
            msg.setCreateTime(LocalDateTime.now());
            messageService.save(msg);
            return msg;
        }

        // 如果用户已经有其他会话，只更新用户列表但不发送加入消息
        messagingTemplate.convertAndSend("/topic/users", userSessions.keySet());
        return null; // 不广播消息
    }

    // 用户离开
    @MessageMapping("/chat.leave")
    @SendTo("/topic/public")
    public Message leave(@Payload Message msg, SimpMessageHeaderAccessor headerAccessor) {
        String username = msg.getSender();

        headerAccessor.getSessionAttributes().remove("username");

        // 只有当用户没有任何会话时才发送离开消息
        Message leaveMessage = new Message();
        leaveMessage.setSender(username);
        leaveMessage.setCreateTime(LocalDateTime.now());

        if (!userSessions.containsKey(username) || userSessions.get(username).isEmpty()) {
            leaveMessage.setType(MessageType.LEAVE.name());
            leaveMessage.setContent(username + " 离开了聊天室");
            messageService.save(leaveMessage);
            return leaveMessage;
        }

        return null; // 不广播消息
    }

    // 获取历史消息
    @MessageMapping("/chat.history")
    @SendTo("/topic/public")
    public List<Message> history() {
        // 获取最近的50条消息作为历史记录
        return messageService.list().stream().skip(Math.max(0, messageService.count() - 50)).toList();
    }

}

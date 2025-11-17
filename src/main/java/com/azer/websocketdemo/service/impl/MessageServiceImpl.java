package com.azer.websocketdemo.service.impl;

import com.azer.websocketdemo.entity.Message;
import com.azer.websocketdemo.mapper.MessageMapper;
import com.azer.websocketdemo.service.MessageService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import org.springframework.stereotype.Service;

@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

}

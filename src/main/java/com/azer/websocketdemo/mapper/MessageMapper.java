package com.azer.websocketdemo.mapper;

import com.azer.websocketdemo.entity.Message;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MessageMapper extends BaseMapper<Message> { }

package com.azer.websocketdemo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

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

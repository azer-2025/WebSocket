package com.azer.websocketdemo.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id; // 主键ID

    private String username; // 用户名

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime; // 创建时间
}

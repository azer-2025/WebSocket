package com.azer.websocketdemo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot主应用类
 * 启动WebSocket聊天应用
 */
@SpringBootApplication
@MapperScan("com.azer.websocketdemo.mapper")
public class WebsocketDemoApplication {

    /**
     * 应用程序入口点
     * 
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        // 启动Spring Boot应用
        SpringApplication.run(WebsocketDemoApplication.class, args);
    }

}
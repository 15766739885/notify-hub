package com.junzhen;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.junzhen.mapper")
public class NotifyHubServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotifyHubServerApplication.class, args);
    }

}

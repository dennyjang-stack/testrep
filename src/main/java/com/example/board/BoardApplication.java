package com.example.board;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * 게시판 REST API 애플리케이션 진입점.
 */
@SpringBootApplication
public class BoardApplication {

    public static void main(String[] args) {
        SpringApplication.run(BoardApplication.class, args);
    }

    /**
     * 서비스 계층에 주입할 시계. 테스트에서는 고정된 {@link Clock}으로 대체해 시간을 결정적으로 만든다.
     */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}

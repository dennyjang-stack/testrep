package com.example.board;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 애플리케이션 컨텍스트가 정상적으로 로드되는지 확인하는 스모크 테스트.
 */
@SpringBootTest
class BoardApplicationTests {

    @Test
    @DisplayName("스프링 컨텍스트가 정상적으로 로드된다")
    void context_loads() {
        // given & when & then (컨텍스트 로딩 자체가 검증)
    }
}

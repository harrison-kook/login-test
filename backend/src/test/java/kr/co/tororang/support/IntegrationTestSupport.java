package kr.co.tororang.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Spring 컨텍스트를 띄우는 테스트의 부모. DB 접속을 테스트 컨테이너로 준다.
 * 공급자 키는 환경변수 이름(KAKAO_CLIENT_ID 등)을 테스트 속성으로 직접 줘서 PC 의 실제 환경변수가 섞이지 않게 한다.
 */
public abstract class IntegrationTestSupport {

    /** 카카오 로그인이 켜진 설정(테스트용 가짜 키 값) */
    public static final String KAKAO_ENABLED = "KAKAO_CLIENT_ID=" + TestKakao.CLIENT_ID;
    /** KAKAO_CLIENT_SECRET 은 선택이므로 비워 둔다 */
    public static final String KAKAO_SECRET_EMPTY = "KAKAO_CLIENT_SECRET=";

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        PostgresTestDatabase.registerProperties(registry);
    }
}

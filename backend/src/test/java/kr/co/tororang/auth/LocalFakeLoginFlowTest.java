package kr.co.tororang.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import kr.co.tororang.member.SocialAccountRepository;
import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.LocalFakeLogin;

/**
 * local-fake 프로필, 키 없음: 로그인 전 과정이 네트워크 없이 성공하고 로그인 회원은 고정 가짜 사용자다
 * (결정 20261218-auth-logout-relogin-fake 8·9).
 */
@SpringBootTest(properties = { "KAKAO_CLIENT_ID=", "KAKAO_CLIENT_SECRET=" })
@ActiveProfiles("local-fake")
@AutoConfigureMockMvc
class LocalFakeLoginFlowTest extends IntegrationTestSupport {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    SocialAccountRepository socialAccountRepository;
    @Autowired
    TransactionTemplate tx;

    @Test
    void 키가_없어도_가짜_공급자로_로그인_전_과정이_성공하고_가짜_사용자로_로그인된다() throws Exception {
        MockHttpSession session = LocalFakeLogin.loginThroughFakeProvider(mockMvc);

        LocalFakeLogin.assertLoggedInAsFakeUser(mockMvc, session);
        Long linkedMemberId = tx.execute(status -> socialAccountRepository
                .findByProviderAndProviderUserId("kakao", LocalFakeLogin.FAKE_PROVIDER_USER_ID)
                .orElseThrow(() -> new AssertionError("가짜 사용자 공급자 계정이 없다"))
                .getMember().getId());
        assertThat(linkedMemberId).isNotNull();
    }

    @Test
    void 가짜_공급자로_다시_로그인해도_같은_가짜_사용자() throws Exception {
        LocalFakeLogin.loginThroughFakeProvider(mockMvc);

        MockHttpSession again = LocalFakeLogin.loginThroughFakeProvider(mockMvc);

        LocalFakeLogin.assertLoggedInAsFakeUser(mockMvc, again);
    }
}

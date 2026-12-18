package kr.co.tororang.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import kr.co.tororang.auth.OAuthProvider;
import kr.co.tororang.auth.SocialLoginErrorCode;
import kr.co.tororang.auth.SocialLoginException;
import kr.co.tororang.auth.SocialProfile;

/**
 * 동시 첫 로그인에서 유일 제약에 진 뒤 다시 조회해도 공급자 계정이 없으면 SocialLoginException(UNKNOWN)이고
 * 원인 예외는 cause 다(결정 20261218-auth-a11y-and-review-nits 4).
 * 실제 DB 로는 "진 뒤 다시 조회해도 없음"을 결정적으로 만들 수 없어 저장소를 테스트 더블로 둔다:
 * 공급자 계정 조회는 늘 비어 있고, 공급자 계정 저장은 유일 제약 위반으로 실패한다(다른 요청이 먼저 넣은 것처럼).
 */
class MemberServiceLostRaceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T01:00:00Z");

    /** 트랜잭션 없이 콜백만 실행하는 트랜잭션 관리자 */
    private static final class NoOpTransactionManager implements PlatformTransactionManager {
        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
        }

        @Override
        public void rollback(TransactionStatus status) {
        }
    }

    @Test
    void 유일_제약에_진_뒤_다시_조회해도_공급자_계정이_없으면_UNKNOWN_이고_원인은_원래_예외() {
        DataIntegrityViolationException conflict =
                new DataIntegrityViolationException("duplicate key value violates unique constraint");
        MemberRepository memberRepository = mock(MemberRepository.class);
        when(memberRepository.save(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(memberRepository.saveAndFlush(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SocialAccountRepository socialAccountRepository = mock(SocialAccountRepository.class);
        when(socialAccountRepository.findByProviderAndProviderUserId(anyString(), anyString()))
                .thenReturn(Optional.empty());
        when(socialAccountRepository.save(any(SocialAccount.class))).thenThrow(conflict);
        when(socialAccountRepository.saveAndFlush(any(SocialAccount.class))).thenThrow(conflict);
        MemberService service = new MemberService(memberRepository, socialAccountRepository,
                Clock.fixed(NOW, ZoneOffset.UTC), new TransactionTemplate(new NoOpTransactionManager()));

        SocialLoginException e = catchThrowableOfType(SocialLoginException.class, () -> service.loginOrRegister(
                new SocialProfile(OAuthProvider.KAKAO, "910020", "경합패배", null)));

        assertThat(e).as("SocialLoginException").isNotNull();
        assertThat(e.errorCode()).as("오류 코드").isEqualTo(SocialLoginErrorCode.UNKNOWN);
        assertThat(e.getCause()).as("원인 예외(유일 제약 위반)").isSameAs(conflict);
    }
}

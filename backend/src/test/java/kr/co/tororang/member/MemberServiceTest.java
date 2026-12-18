package kr.co.tororang.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

import kr.co.tororang.auth.OAuthProvider;
import kr.co.tororang.auth.SocialLoginErrorCode;
import kr.co.tororang.auth.SocialLoginException;
import kr.co.tororang.auth.SocialProfile;
import kr.co.tororang.support.IntegrationTestSupport;
import kr.co.tororang.support.MutableClock;
import kr.co.tororang.support.TestClockConfig;

/**
 * 간편로그인 회원 처리(결정 20261218-auth-scope-member, 20261218-auth-db, 20261218-auth-screens-errors 경계).
 * 첫 로그인 자동 가입, 연결된 공급자 계정이면 그 회원, 같은 이메일이어도 자동 연결 안 함, 이메일 선택.
 * 실제 공급자 로그인(HTTP)은 네트워크가 필요해, 공급자 경계 뒤의 회원 처리를 실제 DB(Testcontainers)로 본다.
 * 공급자 사용자 ID 는 이 클래스 전용(91xxxx)으로 고정해 다른 데이터와 겹치지 않게 한다.
 */
@SpringBootTest(properties = { IntegrationTestSupport.KAKAO_ENABLED, IntegrationTestSupport.KAKAO_SECRET_EMPTY })
@Import(TestClockConfig.class)
class MemberServiceTest extends IntegrationTestSupport {

    private static final Instant T1 = Instant.parse("2026-12-18T01:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-18T05:30:00Z");

    @Autowired
    MemberService memberService;
    @Autowired
    MemberRepository memberRepository;
    @Autowired
    SocialAccountRepository socialAccountRepository;
    @Autowired
    MutableClock clock;
    @Autowired
    TransactionTemplate tx;

    /** DB 에 저장된 회원과 공급자 계정 연결 */
    private record Stored(Long memberId, String nickname, String email, Instant createdAt, Instant lastLoginAt,
            Instant linkedAt) {
    }

    private static SocialProfile kakao(String providerUserId, String nickname, String email) {
        return new SocialProfile(OAuthProvider.KAKAO, providerUserId, nickname, email);
    }

    private Stored storedMemberOf(String provider, String providerUserId) {
        return tx.execute(status -> {
            SocialAccount account = socialAccountRepository.findByProviderAndProviderUserId(provider, providerUserId)
                    .orElseThrow(() -> new AssertionError("연결된 공급자 계정이 없다: " + provider + "/" + providerUserId));
            Member m = memberRepository.findById(account.getMember().getId()).orElseThrow();
            return new Stored(m.getId(), m.getNickname(), m.getEmail(), m.getCreatedAt(), m.getLastLoginAt(),
                    account.getLinkedAt());
        });
    }

    // 정상: 첫 로그인 자동 가입
    @Test
    void 처음_로그인하면_회원과_공급자_계정_연결을_만든다() {
        clock.set(T1);

        Member member = memberService.loginOrRegister(kakao("910001", "첫로그인", "first-910001@example.com"));

        assertThat(member.getId()).isNotNull();
        Stored stored = storedMemberOf("kakao", "910001");
        assertThat(stored.memberId()).isEqualTo(member.getId());
        assertThat(stored.nickname()).isEqualTo("첫로그인");
        assertThat(stored.email()).isEqualTo("first-910001@example.com");
        assertThat(stored.createdAt()).isEqualTo(T1);
        assertThat(stored.lastLoginAt()).isEqualTo(T1);
        assertThat(stored.linkedAt()).isEqualTo(T1);
    }

    // 정상: 재로그인
    @Test
    void 연결된_공급자_계정으로_다시_로그인하면_같은_회원이고_최근_로그인_일시만_바뀐다() {
        clock.set(T1);
        Member first = memberService.loginOrRegister(kakao("910002", "재로그인", null));
        clock.set(T2);

        Member second = memberService.loginOrRegister(kakao("910002", "재로그인", null));

        assertThat(second.getId()).isEqualTo(first.getId());
        Stored stored = storedMemberOf("kakao", "910002");
        assertThat(stored.memberId()).isEqualTo(first.getId());
        assertThat(stored.createdAt()).isEqualTo(T1);
        assertThat(stored.lastLoginAt()).isEqualTo(T2);
        assertThat(stored.linkedAt()).isEqualTo(T1);
    }

    // 재로그인은 저장값 유지(결정 20261218-auth-logout-relogin-fake)
    @Test
    void 다시_로그인할_때_공급자_닉네임_이메일이_달라도_가입_때_값을_유지한다() {
        clock.set(T1);
        Member first = memberService.loginOrRegister(kakao("910009", "가입닉", "join-910009@example.com"));
        clock.set(T2);

        Member again = memberService.loginOrRegister(kakao("910009", "바뀐닉", "changed-910009@example.com"));

        assertThat(again.getId()).isEqualTo(first.getId());
        assertThat(again.getNickname()).isEqualTo("가입닉");
        assertThat(again.getEmail()).isEqualTo("join-910009@example.com");
        Stored stored = storedMemberOf("kakao", "910009");
        assertThat(stored.nickname()).isEqualTo("가입닉");
        assertThat(stored.email()).isEqualTo("join-910009@example.com");
        assertThat(stored.lastLoginAt()).isEqualTo(T2);
    }

    @Test
    void 다시_로그인할_때_닉네임이_없어도_저장된_닉네임으로_로그인한다() {
        clock.set(T1);
        Member first = memberService.loginOrRegister(kakao("910010", "저장닉", null));
        clock.set(T2);

        Member again = memberService.loginOrRegister(kakao("910010", null, null));

        assertThat(again.getId()).isEqualTo(first.getId());
        assertThat(again.getNickname()).isEqualTo("저장닉");
        Stored stored = storedMemberOf("kakao", "910010");
        assertThat(stored.nickname()).isEqualTo("저장닉");
        assertThat(stored.lastLoginAt()).isEqualTo(T2);
    }

    // 오류: 첫 로그인 닉네임 없음
    @Test
    void 첫_로그인인데_닉네임이_없으면_MISSING_REQUIRED_ATTRIBUTE_이고_회원을_만들지_않는다() {
        clock.set(T1);

        SocialLoginException e = catchThrowableOfType(SocialLoginException.class,
                () -> memberService.loginOrRegister(kakao("910011", null, "no-nick-910011@example.com")));

        assertThat(e).as("SocialLoginException").isNotNull();
        assertThat(e.errorCode()).isEqualTo(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE);
        assertThat(socialAccountRepository.findByProviderAndProviderUserId("kakao", "910011")).isEmpty();
    }

    // 경계: 이메일 선택
    @Test
    void 이메일이_없어도_가입하고_이메일은_비어_있다() {
        clock.set(T1);

        memberService.loginOrRegister(kakao("910003", "이메일없음", null));

        Stored stored = storedMemberOf("kakao", "910003");
        assertThat(stored.nickname()).isEqualTo("이메일없음");
        assertThat(stored.email()).isNull();
    }

    // 경계: 같은 이메일 자동 연결 안 함
    @Test
    void 같은_이메일이라도_다른_공급자_계정이면_별개_회원이다() {
        clock.set(T1);
        String sameEmail = "same-910004@example.com";

        Member a = memberService.loginOrRegister(kakao("910004", "회원A", sameEmail));
        Member b = memberService.loginOrRegister(kakao("910005", "회원B", sameEmail));

        assertThat(b.getId()).isNotEqualTo(a.getId());
        assertThat(storedMemberOf("kakao", "910004").memberId()).isEqualTo(a.getId());
        assertThat(storedMemberOf("kakao", "910005").memberId()).isEqualTo(b.getId());
    }

    // 경계: 공급자 2개 전제 — 공급자가 다르면 같은 공급자 사용자 ID 라도 별개 계정
    @Test
    void 공급자가_다르면_같은_공급자_사용자_ID_와_이메일이라도_별개_회원이다() {
        clock.set(T1);
        String sameEmail = "same-910006@example.com";

        Member kakaoMember = memberService.loginOrRegister(kakao("910006", "카카오쪽", sameEmail));
        Member naverMember = memberService.loginOrRegister(
                new SocialProfile(OAuthProvider.NAVER, "910006", "네이버쪽", sameEmail));

        assertThat(naverMember.getId()).isNotEqualTo(kakaoMember.getId());
        assertThat(storedMemberOf("kakao", "910006").nickname()).isEqualTo("카카오쪽");
        assertThat(storedMemberOf("naver", "910006").nickname()).isEqualTo("네이버쪽");
    }

    // 경계: 같은 공급자 계정의 동시 첫 로그인
    @Test
    void 같은_공급자_계정으로_동시에_처음_로그인해도_회원은_하나만_생기고_두_요청_모두_그_회원으로_로그인된다() throws Exception {
        clock.set(T1);
        String nickname = "동시로그인-910007";
        SocialProfile profile = kakao("910007", nickname, null);
        int threads = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Member>> futures = new ArrayList<>();
        List<Optional<Member>> results = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    go.await();
                    return memberService.loginOrRegister(profile);
                }));
            }
            ready.await(10, TimeUnit.SECONDS);
            go.countDown();
            for (Future<Member> f : futures) {
                try {
                    results.add(Optional.of(f.get(30, TimeUnit.SECONDS)));
                } catch (ExecutionException e) {
                    results.add(Optional.empty());
                }
            }
        } finally {
            executor.shutdownNow();
        }

        Stored stored = storedMemberOf("kakao", "910007");
        // 유일 제약에 진 요청도 이미 만들어진 회원을 다시 찾아 그 회원으로 로그인된다(결정 20261218-auth-login-hardening)
        assertThat(results).as("두 요청 모두 로그인된다").allMatch(Optional::isPresent);
        assertThat(results).extracting(r -> r.orElseThrow().getId())
                .as("두 요청의 회원")
                .containsOnly(stored.memberId());
        List<Long> sameNicknameIds = tx.execute(status -> memberRepository.findAll().stream()
                .filter(m -> nickname.equals(m.getNickname()))
                .map(Member::getId)
                .toList());
        assertThat(sameNicknameIds).as("같은 공급자 계정으로 만들어진 회원").containsExactly(stored.memberId());
    }
}

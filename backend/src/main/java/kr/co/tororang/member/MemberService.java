package kr.co.tororang.member;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import kr.co.tororang.auth.SocialLoginErrorCode;
import kr.co.tororang.auth.SocialLoginException;
import kr.co.tororang.auth.SocialProfile;

/**
 * 간편로그인 회원 처리(결정 20261218-auth-scope-member).
 * 연결된 공급자 계정이면 그 회원, 없으면 자동 가입. 같은 이메일이어도 자동 연결하지 않는다.
 */
@Service
public class MemberService {

    private final MemberRepository memberRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final Clock clock;
    private final TransactionTemplate tx;

    public MemberService(MemberRepository memberRepository, SocialAccountRepository socialAccountRepository,
            Clock clock, TransactionTemplate tx) {
        this.memberRepository = memberRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.clock = clock;
        this.tx = tx;
    }

    /**
     * 로그인한 회원(새로 만들었으면 새 회원). 최근 로그인 일시를 지금으로 둔다.
     * 재로그인은 닉네임·이메일을 바꾸지 않는다.
     * 같은 공급자 계정의 동시 첫 로그인에서 유일 제약에 지면 이미 만들어진 회원으로 로그인한다
     * (결정 20261218-auth-login-hardening 8). 가입과 재조회는 각각 따로 커밋한다.
     * 진 뒤 다시 조회해도 공급자 계정이 없으면 UNKNOWN(원인은 유일 제약 위반, 결정 20261218-auth-a11y-and-review-nits 4).
     *
     * @throws kr.co.tororang.auth.SocialLoginException 첫 로그인인데 닉네임이 없으면 MISSING_REQUIRED_ATTRIBUTE
     */
    public Member loginOrRegister(SocialProfile profile) {
        Optional<Member> existing = tx.execute(status -> relogin(profile));
        if (existing.isPresent()) {
            return existing.get();
        }
        if (profile.nickname() == null || profile.nickname().isBlank()) {
            throw new SocialLoginException(SocialLoginErrorCode.MISSING_REQUIRED_ATTRIBUTE);
        }
        try {
            return tx.execute(status -> register(profile));
        } catch (DataIntegrityViolationException lostRace) {
            return tx.execute(status -> relogin(profile))
                    .orElseThrow(() -> new SocialLoginException(SocialLoginErrorCode.UNKNOWN, lostRace));
        }
    }

    private Optional<Member> relogin(SocialProfile profile) {
        return socialAccountRepository
                .findByProviderAndProviderUserId(profile.provider().registrationId(), profile.providerUserId())
                .map(account -> {
                    Member member = account.getMember();
                    member.recordLogin(clock.instant());
                    return member;
                });
    }

    private Member register(SocialProfile profile) {
        Instant now = clock.instant();
        Member member = memberRepository.save(new Member(profile.nickname(), profile.email(), now));
        socialAccountRepository.save(
                new SocialAccount(member, profile.provider().registrationId(), profile.providerUserId(), now));
        return member;
    }
}

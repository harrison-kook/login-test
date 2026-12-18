package kr.co.tororang.member;

import java.time.Clock;

import org.springframework.stereotype.Service;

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

    public MemberService(MemberRepository memberRepository, SocialAccountRepository socialAccountRepository,
            Clock clock) {
        this.memberRepository = memberRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.clock = clock;
    }

    /**
     * 로그인한 회원(새로 만들었으면 새 회원). 최근 로그인 일시를 지금으로 둔다.
     * 재로그인은 닉네임·이메일을 바꾸지 않는다.
     *
     * @throws kr.co.tororang.auth.SocialLoginException 첫 로그인인데 닉네임이 없으면 MISSING_REQUIRED_ATTRIBUTE
     */
    public Member loginOrRegister(SocialProfile profile) {
        throw new UnsupportedOperationException("구현 전");
    }
}

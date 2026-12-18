package kr.co.tororang.auth;

/**
 * 공급자에서 받은 사용자 정보. nickname·email 은 공급자가 주지 않으면 null 이다.
 * 닉네임 필수는 첫 로그인(가입) 때만 본다. 결정 20261218-auth-scope-member, 20261218-auth-logout-relogin-fake.
 */
public record SocialProfile(OAuthProvider provider, String providerUserId, String nickname, String email) {
}

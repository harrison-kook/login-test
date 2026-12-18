package kr.co.tororang.auth;

/**
 * 공급자에서 받은 사용자 정보. nickname 필수, email 은 선택(null 가능). 결정 20261218-auth-scope-member.
 */
public record SocialProfile(OAuthProvider provider, String providerUserId, String nickname, String email) {
}

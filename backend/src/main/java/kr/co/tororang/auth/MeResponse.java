package kr.co.tororang.auth;

/** GET /api/me 응답. email 은 없으면 null. */
public record MeResponse(Long memberId, String nickname, String email) {
}

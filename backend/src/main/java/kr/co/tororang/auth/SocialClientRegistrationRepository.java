package kr.co.tororang.auth;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/**
 * 켜진 공급자 등록. 켜진 공급자가 없어도(키 없음) 앱이 뜨도록 빈 목록을 허용한다
 * (Spring 의 InMemoryClientRegistrationRepository 는 빈 목록을 받지 않는다). 결정 20261218-auth-oauth-flow.
 */
class SocialClientRegistrationRepository implements ClientRegistrationRepository {

    private final Map<String, ClientRegistration> registrations;

    SocialClientRegistrationRepository(List<ClientRegistration> registrations) {
        this.registrations = registrations.stream()
                .collect(Collectors.toUnmodifiableMap(ClientRegistration::getRegistrationId, Function.identity()));
    }

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        return registrationId == null ? null : registrations.get(registrationId);
    }
}

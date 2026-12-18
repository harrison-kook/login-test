package kr.co.tororang.auth;

import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.FormHttpMessageConverter;
import org.springframework.security.oauth2.client.http.OAuth2ErrorResponseErrorHandler;
import org.springframework.security.oauth2.core.http.converter.OAuth2AccessTokenResponseHttpMessageConverter;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

/**
 * 공급자 호출용 HTTP 클라이언트. Spring Security 기본 구성(메시지 변환기·오류 처리기)과 같고,
 * 시간 제한(app.oauth.http.*)만 더한다. 결정 20261218-auth-provider-timeout.
 */
final class SocialOAuthHttpClients {

    private SocialOAuthHttpClients() {
    }

    static ClientHttpRequestFactory requestFactory(SocialOAuthHttpProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.connectTimeout());
        factory.setReadTimeout(properties.readTimeout());
        return factory;
    }

    /** 토큰 호출용(RestClientAuthorizationCodeTokenResponseClient 기본 구성 + 시간 제한) */
    static RestClient tokenRestClient(SocialOAuthHttpProperties properties) {
        return RestClient.builder()
                .requestFactory(requestFactory(properties))
                .configureMessageConverters(converters -> {
                    converters.addCustomConverter(new FormHttpMessageConverter());
                    converters.addCustomConverter(new OAuth2AccessTokenResponseHttpMessageConverter());
                })
                .defaultStatusHandler(new OAuth2ErrorResponseErrorHandler())
                .build();
    }

    /** 사용자 정보 호출용(DefaultOAuth2UserService 기본 구성 + 시간 제한) */
    static RestTemplate userInfoRestTemplate(SocialOAuthHttpProperties properties) {
        RestTemplate restTemplate = new RestTemplate(requestFactory(properties));
        restTemplate.setErrorHandler(new OAuth2ErrorResponseErrorHandler());
        return restTemplate;
    }
}

package com.gazeus.clippercreator.youtube;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.repository.UserRepository;
import com.gazeus.clippercreator.settings.SocialPlatform;
import com.gazeus.clippercreator.settings.UserSocialAccount;
import com.gazeus.clippercreator.settings.UserSocialAccountRepository;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Instant;
import java.util.Map;

@Service
public class YouTubeOAuthService {

    private static final String AUTH_URL = "https://accounts.google.com/o/oauth2/v2/auth";
    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";
    private static final String SCOPE = "https://www.googleapis.com/auth/youtube.upload";

    private final YouTubeApiProperties properties;
    private final UserRepository userRepository;
    private final UserSocialAccountRepository socialAccountRepository;
    private final RestClient restClient;

    public YouTubeOAuthService(YouTubeApiProperties properties,
                               UserRepository userRepository,
                               UserSocialAccountRepository socialAccountRepository,
                               RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.restClient = restClientBuilder.build();
    }

    public boolean isConfigured() {
        return properties.isConfigured();
    }

    public String authorizationUrl(String email, String redirectUri, String state) {
        OAuthCredentials credentials = credentialsFor(email);
        return UriComponentsBuilder.fromUriString(AUTH_URL)
                .queryParam("client_id", credentials.clientId())
                .queryParam("redirect_uri", redirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", SCOPE)
                .queryParam("access_type", "offline")
                .queryParam("prompt", "consent")
                .queryParam("state", state)
                .build()
                .toUriString();
    }

    @Transactional
    public void handleCallback(String email, String code, String redirectUri) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(email));
        UserSocialAccount account = socialAccountRepository.findByUserAndPlatform(user, SocialPlatform.YOUTUBE)
                .orElseGet(() -> new UserSocialAccount(user, SocialPlatform.YOUTUBE));
        OAuthCredentials credentials = credentialsFor(account);
        TokenResponse token = requestToken(tokenRequest(credentials, code, redirectUri));
        account.updateOAuthTokens(token.accessToken(), token.refreshToken(), expiresAt(token.expiresIn()));
        socialAccountRepository.save(account);
    }

    @Transactional
    public String validAccessToken(UserSocialAccount account) {
        if (account.getAccessToken() != null
                && account.getTokenExpiresAt() != null
                && account.getTokenExpiresAt().isAfter(Instant.now().plusSeconds(60))) {
            return account.getAccessToken();
        }
        if (!account.hasRefreshToken()) {
            throw new YouTubePublishingException("Conecte o YouTube novamente para autorizar uploads.");
        }
        TokenResponse token = requestToken(refreshRequest(credentialsFor(account), account.getRefreshToken()));
        account.updateOAuthTokens(token.accessToken(), token.refreshToken(), expiresAt(token.expiresIn()));
        socialAccountRepository.save(account);
        return account.getAccessToken();
    }

    private MultiValueMap<String, String> tokenRequest(OAuthCredentials credentials, String code, String redirectUri) {
        MultiValueMap<String, String> form = baseTokenForm(credentials);
        form.add("code", code);
        form.add("redirect_uri", redirectUri);
        form.add("grant_type", "authorization_code");
        return form;
    }

    private MultiValueMap<String, String> refreshRequest(OAuthCredentials credentials, String refreshToken) {
        MultiValueMap<String, String> form = baseTokenForm(credentials);
        form.add("refresh_token", refreshToken);
        form.add("grant_type", "refresh_token");
        return form;
    }

    private MultiValueMap<String, String> baseTokenForm(OAuthCredentials credentials) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", credentials.clientId());
        form.add("client_secret", credentials.clientSecret());
        return form;
    }

    private OAuthCredentials credentialsFor(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(email));
        UserSocialAccount account = socialAccountRepository.findByUserAndPlatform(user, SocialPlatform.YOUTUBE)
                .orElse(null);
        return credentialsFor(account);
    }

    private OAuthCredentials credentialsFor(UserSocialAccount account) {
        if (account != null && account.hasOAuthCredentials()) {
            return new OAuthCredentials(account.getOAuthClientId(), account.getOAuthClientSecret());
        }
        if (properties.isConfigured()) {
            return new OAuthCredentials(properties.getClientId(), properties.getClientSecret());
        }
        throw new YouTubePublishingException("Informe Client ID e Client Secret do YouTube nas configuracoes.");
    }

    private TokenResponse requestToken(MultiValueMap<String, String> form) {
        try {
            Map<?, ?> response = restClient.post()
                    .uri(TOKEN_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            if (response == null || response.get("access_token") == null) {
                throw new YouTubePublishingException("O Google nao retornou token de acesso.");
            }
            return new TokenResponse(
                    response.get("access_token").toString(),
                    response.get("refresh_token") == null ? null : response.get("refresh_token").toString(),
                    response.get("expires_in") == null ? 3600 : Integer.parseInt(response.get("expires_in").toString())
            );
        } catch (RuntimeException e) {
            if (e instanceof YouTubePublishingException) {
                throw e;
            }
            throw new YouTubePublishingException("Nao foi possivel autorizar o YouTube.", e);
        }
    }

    private Instant expiresAt(int expiresIn) {
        return Instant.now().plusSeconds(Math.max(60, expiresIn));
    }

    private record TokenResponse(String accessToken, String refreshToken, int expiresIn) {
    }

    private record OAuthCredentials(String clientId, String clientSecret) {
    }
}

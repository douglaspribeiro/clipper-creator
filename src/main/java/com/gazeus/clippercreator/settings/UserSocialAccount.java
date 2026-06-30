package com.gazeus.clippercreator.settings;

import com.gazeus.clippercreator.model.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "user_social_accounts",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "platform"}))
public class UserSocialAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SocialPlatform platform;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "display_name", length = 120)
    private String displayName;

    @Column(name = "oauth_client_id", length = 512)
    private String oauthClientId;

    @Column(name = "oauth_client_secret", length = 512)
    private String oauthClientSecret;

    @Column(name = "access_token", columnDefinition = "TEXT")
    private String accessToken;

    @Column(name = "refresh_token", columnDefinition = "TEXT")
    private String refreshToken;

    @Column(name = "token_expires_at")
    private Instant tokenExpiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserSocialAccount() {
    }

    public UserSocialAccount(User user, SocialPlatform platform) {
        this.user = user;
        this.platform = platform;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public SocialPlatform getPlatform() {
        return platform;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public Instant getTokenExpiresAt() {
        return tokenExpiresAt;
    }

    public String getOAuthClientId() {
        return oauthClientId;
    }

    public String getOAuthClientSecret() {
        return oauthClientSecret;
    }

    public boolean hasOAuthCredentials() {
        return oauthClientId != null && !oauthClientId.isBlank()
                && oauthClientSecret != null && !oauthClientSecret.isBlank();
    }

    public boolean hasRefreshToken() {
        return refreshToken != null && !refreshToken.isBlank();
    }

    public void update(boolean enabled, String displayName) {
        this.enabled = enabled;
        this.displayName = displayName == null || displayName.isBlank() ? null : displayName.trim();
    }

    public void update(boolean enabled, String displayName, String oauthClientId, String oauthClientSecret) {
        update(enabled, displayName);
        this.oauthClientId = oauthClientId == null || oauthClientId.isBlank() ? null : oauthClientId.trim();
        if (oauthClientSecret != null && !oauthClientSecret.isBlank()) {
            this.oauthClientSecret = oauthClientSecret.trim();
        }
    }

    public void updateOAuthTokens(String accessToken, String refreshToken, Instant tokenExpiresAt) {
        this.enabled = true;
        this.accessToken = accessToken;
        if (refreshToken != null && !refreshToken.isBlank()) {
            this.refreshToken = refreshToken;
        }
        this.tokenExpiresAt = tokenExpiresAt;
    }
}

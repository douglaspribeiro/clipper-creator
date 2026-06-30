package com.gazeus.clippercreator.settings;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Map;

@Service
public class SettingsService {

    private final UserRepository userRepository;
    private final UserVideoSettingsRepository videoSettingsRepository;
    private final UserSocialAccountRepository socialAccountRepository;

    public SettingsService(UserRepository userRepository,
                           UserVideoSettingsRepository videoSettingsRepository,
                           UserSocialAccountRepository socialAccountRepository) {
        this.userRepository = userRepository;
        this.videoSettingsRepository = videoSettingsRepository;
        this.socialAccountRepository = socialAccountRepository;
    }

    @Transactional
    public UserVideoSettings videoSettingsFor(String email) {
        return videoSettingsFor(loadUser(email));
    }

    @Transactional
    public UserVideoSettings videoSettingsFor(User user) {
        return videoSettingsRepository.findByUser(user)
                .orElseGet(() -> videoSettingsRepository.save(new UserVideoSettings(user)));
    }

    @Transactional(readOnly = true)
    public SettingsForm settingsForm(String email) {
        User user = loadUser(email);
        UserVideoSettings videoSettings = videoSettingsRepository.findByUser(user)
                .orElseGet(() -> new UserVideoSettings(user));
        SettingsForm form = new SettingsForm();
        form.setDownloadQuality(videoSettings.getDownloadQuality());

        Map<SocialPlatform, UserSocialAccount> accounts = socialAccountsByPlatform(user);
        UserSocialAccount instagram = accounts.get(SocialPlatform.INSTAGRAM);
        if (instagram != null) {
            form.setInstagramEnabled(instagram.isEnabled());
            form.setInstagramDisplayName(instagram.getDisplayName());
        }
        UserSocialAccount youtube = accounts.get(SocialPlatform.YOUTUBE);
        if (youtube != null) {
            form.setYoutubeEnabled(youtube.isEnabled());
            form.setYoutubeDisplayName(youtube.getDisplayName());
            form.setYoutubeClientId(youtube.getOAuthClientId());
        }
        UserSocialAccount tiktok = accounts.get(SocialPlatform.TIKTOK);
        if (tiktok != null) {
            form.setTiktokEnabled(tiktok.isEnabled());
            form.setTiktokDisplayName(tiktok.getDisplayName());
        }
        return form;
    }

    @Transactional
    public void updateSettings(String email, SettingsForm form) {
        User user = loadUser(email);
        videoSettingsFor(user).updateDownloadQuality(form.getDownloadQuality());
        updateSocial(user, SocialPlatform.INSTAGRAM, form.isInstagramEnabled(), form.getInstagramDisplayName());
        updateYouTubeSocial(user, form);
        updateSocial(user, SocialPlatform.TIKTOK, form.isTiktokEnabled(), form.getTiktokDisplayName());
    }

    @Transactional(readOnly = true)
    public Map<SocialPlatform, UserSocialAccount> socialAccountsByPlatform(String email) {
        return socialAccountsByPlatform(loadUser(email));
    }

    @Transactional(readOnly = true)
    public boolean youtubeConnected(String email) {
        User user = loadUser(email);
        return socialAccountRepository.findByUserAndPlatform(user, SocialPlatform.YOUTUBE)
                .map(account -> account.isEnabled() && account.hasRefreshToken())
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public boolean youtubeOAuthConfigured(String email) {
        User user = loadUser(email);
        return socialAccountRepository.findByUserAndPlatform(user, SocialPlatform.YOUTUBE)
                .map(UserSocialAccount::hasOAuthCredentials)
                .orElse(false);
    }

    private Map<SocialPlatform, UserSocialAccount> socialAccountsByPlatform(User user) {
        Map<SocialPlatform, UserSocialAccount> accounts = new EnumMap<>(SocialPlatform.class);
        socialAccountRepository.findByUserOrderByPlatformAsc(user)
                .forEach(account -> accounts.put(account.getPlatform(), account));
        return accounts;
    }

    private void updateSocial(User user, SocialPlatform platform, boolean enabled, String displayName) {
        UserSocialAccount account = socialAccountRepository.findByUserAndPlatform(user, platform)
                .orElseGet(() -> new UserSocialAccount(user, platform));
        account.update(enabled, displayName);
        socialAccountRepository.save(account);
    }

    private void updateYouTubeSocial(User user, SettingsForm form) {
        UserSocialAccount account = socialAccountRepository.findByUserAndPlatform(user, SocialPlatform.YOUTUBE)
                .orElseGet(() -> new UserSocialAccount(user, SocialPlatform.YOUTUBE));
        account.update(form.isYoutubeEnabled(), form.getYoutubeDisplayName(),
                form.getYoutubeClientId(), form.getYoutubeClientSecret());
        socialAccountRepository.save(account);
    }

    private User loadUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(email));
    }
}

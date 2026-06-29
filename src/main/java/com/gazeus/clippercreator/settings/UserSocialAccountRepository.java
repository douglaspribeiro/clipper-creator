package com.gazeus.clippercreator.settings;

import com.gazeus.clippercreator.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserSocialAccountRepository extends JpaRepository<UserSocialAccount, Long> {

    List<UserSocialAccount> findByUserOrderByPlatformAsc(User user);

    Optional<UserSocialAccount> findByUserAndPlatform(User user, SocialPlatform platform);
}

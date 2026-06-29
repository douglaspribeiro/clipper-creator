package com.gazeus.clippercreator.settings;

import com.gazeus.clippercreator.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserVideoSettingsRepository extends JpaRepository<UserVideoSettings, Long> {

    Optional<UserVideoSettings> findByUser(User user);
}

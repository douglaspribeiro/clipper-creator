package com.gazeus.clippercreator.repository;

import com.gazeus.clippercreator.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class UserRepositoryTest {

    @Autowired
    UserRepository repository;

    @Test
    void savesAndFindsByEmail() {
        User u = new User("creator@example.com", "hashed-pw");
        repository.save(u);

        assertThat(repository.findByEmail("creator@example.com")).isPresent();
        assertThat(repository.findByEmail("nope@example.com")).isEmpty();
        assertThat(repository.existsByEmail("creator@example.com")).isTrue();
    }
}

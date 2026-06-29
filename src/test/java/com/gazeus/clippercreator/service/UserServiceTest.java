package com.gazeus.clippercreator.service;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private final UserRepository repository = mock(UserRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final UserService service = new UserService(repository, encoder);

    @Test
    void registersHashingThePassword() {
        when(repository.existsByEmail("new@example.com")).thenReturn(false);
        when(repository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User created = service.register("new@example.com", "secret123");

        assertThat(created.getEmail()).isEqualTo("new@example.com");
        assertThat(created.getPasswordHash()).isNotEqualTo("secret123");
        assertThat(encoder.matches("secret123", created.getPasswordHash())).isTrue();
        verify(repository).save(any(User.class));
    }

    @Test
    void rejectsDuplicateEmail() {
        when(repository.existsByEmail("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register("dup@example.com", "secret123"))
                .isInstanceOf(EmailAlreadyUsedException.class);
        verify(repository, never()).save(any());
    }
}

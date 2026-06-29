# Clipper Creator — Plano 1: Fundação & Autenticação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Subir um app Spring Boot (Java 25) com MySQL, entidade `User`, Spring Security com login por formulário e auto-cadastro (BCrypt), e um layout base dark em JSP/Bootstrap 5. Estado final: registrar, logar, deslogar e ver uma home autenticada com o e-mail do usuário.

**Architecture:** Monólito Spring Boot empacotado como **WAR** (necessário para JSP com Tomcat embutido). JPA/Hibernate sobre MySQL em runtime; H2 (modo MySQL) nas suítes de teste para velocidade. Spring Security com `UserDetailsService` customizado sobre a tabela `users`.

**Tech Stack:** Java 25, Spring Boot 3.5.x, Maven, Spring Web/Data JPA/Security/Validation, MySQL Connector/J, Tomcat Jasper + JSTL (JSP), Bootstrap 5 + jQuery (CDN), JUnit 5, spring-security-test, H2 (teste).

---

## Estrutura de arquivos (Plano 1)

```
pom.xml                                            packaging=war, deps
docker-compose.dev.yml                             só MySQL para desenvolvimento
src/main/resources/application.properties          config MySQL (runtime)
src/test/resources/application-test.properties      config H2 (teste)
src/main/java/com/gazeus/clippercreator/
  ClipperCreatorApplication.java                    main + SpringBootServletInitializer
  config/SecurityConfig.java                        filter chain, BCrypt, UserDetailsService
  model/User.java                                   entidade JPA
  repository/UserRepository.java                    Spring Data JPA
  service/UserService.java                          register + load por email
  service/EmailAlreadyUsedException.java            exceção de domínio
  controller/HomeController.java                    GET / (autenticado)
  controller/RegistrationController.java            GET/POST /register
  dto/RegisterForm.java                             form de cadastro com validação
src/main/webapp/WEB-INF/jsp/
  layout/head.jspf                                  <head> + Bootstrap dark
  home.jsp                                          home autenticada
  login.jsp                                         formulário de login
  register.jsp                                      formulário de cadastro
src/test/java/com/gazeus/clippercreator/
  ClipperCreatorApplicationTests.java               context loads
  repository/UserRepositoryTest.java
  service/UserServiceTest.java
  controller/RegistrationControllerTest.java
  controller/SecurityIntegrationTest.java
```

---

### Task 1: Skeleton Maven + Spring Boot (WAR)

**Files:**
- Create: `pom.xml`
- Create: `src/main/java/com/gazeus/clippercreator/ClipperCreatorApplication.java`
- Create: `src/main/resources/application.properties`
- Create: `src/test/resources/application-test.properties`
- Create: `.gitignore`
- Test: `src/test/java/com/gazeus/clippercreator/ClipperCreatorApplicationTests.java`

- [ ] **Step 1: Criar `pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.5</version>
        <relativePath/>
    </parent>

    <groupId>com.gazeus</groupId>
    <artifactId>clipper-creator</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <packaging>war</packaging>
    <name>clipper-creator</name>

    <properties>
        <java.version>25</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- JSP -->
        <dependency>
            <groupId>org.apache.tomcat.embed</groupId>
            <artifactId>tomcat-embed-jasper</artifactId>
            <scope>provided</scope>
        </dependency>
        <dependency>
            <groupId>org.glassfish.web</groupId>
            <artifactId>jakarta.servlet.jsp.jstl</artifactId>
        </dependency>
        <dependency>
            <groupId>jakarta.servlet.jsp.jstl</groupId>
            <artifactId>jakarta.servlet.jsp.jstl-api</artifactId>
        </dependency>

        <!-- Necessário p/ WAR executável com Tomcat embutido -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-tomcat</artifactId>
            <scope>provided</scope>
        </dependency>

        <!-- DB runtime -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- Testes -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>com.h2database</groupId>
            <artifactId>h2</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>clipper-creator</finalName>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: Criar `.gitignore`**

```gitignore
target/
*.class
.idea/
*.iml
.DS_Store
/storage/
```

- [ ] **Step 3: Criar classe principal** `src/main/java/com/gazeus/clippercreator/ClipperCreatorApplication.java`

```java
package com.gazeus.clippercreator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

@SpringBootApplication
public class ClipperCreatorApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(ClipperCreatorApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(ClipperCreatorApplication.class, args);
    }
}
```

- [ ] **Step 4: Criar `src/main/resources/application.properties`** (runtime MySQL)

```properties
spring.application.name=clipper-creator

spring.datasource.url=jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/${DB_NAME:clipper}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
spring.datasource.username=${DB_USER:clipper}
spring.datasource.password=${DB_PASSWORD:clipper}

spring.jpa.hibernate.ddl-auto=update
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect
spring.jpa.open-in-view=false

spring.mvc.view.prefix=/WEB-INF/jsp/
spring.mvc.view.suffix=.jsp
```

- [ ] **Step 5: Criar `src/test/resources/application-test.properties`** (H2 modo MySQL)

```properties
spring.datasource.url=jdbc:h2:mem:clipper;MODE=MySQL;DB_CLOSE_DELAY=-1
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect
```

- [ ] **Step 6: Escrever o teste de contexto** `src/test/java/com/gazeus/clippercreator/ClipperCreatorApplicationTests.java`

```java
package com.gazeus.clippercreator;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ClipperCreatorApplicationTests {

    @Test
    void contextLoads() {
    }
}
```

- [ ] **Step 7: Rodar o teste e verificar que passa**

Run: `mvn -q test -Dtest=ClipperCreatorApplicationTests`
Expected: BUILD SUCCESS, 1 teste passando (o contexto sobe com H2; Spring Security gera senha default no log, tudo bem).

- [ ] **Step 8: Commit**

```bash
git add pom.xml .gitignore src/main/java src/main/resources src/test
git commit -m "chore: skeleton Spring Boot (WAR) + perfil de teste H2"
```

---

### Task 2: MySQL de desenvolvimento via Docker Compose

**Files:**
- Create: `docker-compose.dev.yml`

> Apenas o MySQL para desenvolvimento local. O empacotamento Docker da aplicação fica no Plano 4.

- [ ] **Step 1: Criar `docker-compose.dev.yml`**

```yaml
services:
  mysql:
    image: mysql:8.0
    container_name: clipper-mysql-dev
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: clipper
      MYSQL_USER: clipper
      MYSQL_PASSWORD: clipper
    ports:
      - "3306:3306"
    volumes:
      - clipper_mysql_data:/var/lib/mysql

volumes:
  clipper_mysql_data:
```

- [ ] **Step 2: Subir o MySQL e verificar**

Run: `docker compose -f docker-compose.dev.yml up -d && sleep 15 && docker exec clipper-mysql-dev mysqladmin ping -uclipper -pclipper`
Expected: `mysqld is alive`

- [ ] **Step 3: Commit**

```bash
git add docker-compose.dev.yml
git commit -m "chore: MySQL de desenvolvimento via docker-compose"
```

---

### Task 3: Entidade User + repositório

**Files:**
- Create: `src/main/java/com/gazeus/clippercreator/model/User.java`
- Create: `src/main/java/com/gazeus/clippercreator/repository/UserRepository.java`
- Test: `src/test/java/com/gazeus/clippercreator/repository/UserRepositoryTest.java`

- [ ] **Step 1: Escrever o teste do repositório (falha)**

```java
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
```

- [ ] **Step 2: Rodar o teste e verificar que falha**

Run: `mvn -q test -Dtest=UserRepositoryTest`
Expected: FAIL — não compila (`User` e `UserRepository` não existem).

- [ ] **Step 3: Criar a entidade** `src/main/java/com/gazeus/clippercreator/model/User.java`

```java
package com.gazeus.clippercreator.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users",
        uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected User() {
    }

    public User(String email, String passwordHash) {
        this.email = email;
        this.passwordHash = passwordHash;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
```

- [ ] **Step 4: Criar o repositório** `src/main/java/com/gazeus/clippercreator/repository/UserRepository.java`

```java
package com.gazeus.clippercreator.repository;

import com.gazeus.clippercreator.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
```

- [ ] **Step 5: Rodar o teste e verificar que passa**

Run: `mvn -q test -Dtest=UserRepositoryTest`
Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/gazeus/clippercreator/model src/main/java/com/gazeus/clippercreator/repository src/test
git commit -m "feat: entidade User e UserRepository"
```

---

### Task 4: UserService (cadastro com BCrypt + e-mail único)

**Files:**
- Create: `src/main/java/com/gazeus/clippercreator/service/EmailAlreadyUsedException.java`
- Create: `src/main/java/com/gazeus/clippercreator/service/UserService.java`
- Test: `src/test/java/com/gazeus/clippercreator/service/UserServiceTest.java`

- [ ] **Step 1: Escrever o teste (falha)**

```java
package com.gazeus.clippercreator.service;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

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
```

- [ ] **Step 2: Rodar e verificar que falha**

Run: `mvn -q test -Dtest=UserServiceTest`
Expected: FAIL — não compila (`UserService`/`EmailAlreadyUsedException` não existem).

- [ ] **Step 3: Criar a exceção** `src/main/java/com/gazeus/clippercreator/service/EmailAlreadyUsedException.java`

```java
package com.gazeus.clippercreator.service;

public class EmailAlreadyUsedException extends RuntimeException {
    public EmailAlreadyUsedException(String email) {
        super("E-mail já cadastrado: " + email);
    }
}
```

- [ ] **Step 4: Criar o serviço** `src/main/java/com/gazeus/clippercreator/service/UserService.java`

```java
package com.gazeus.clippercreator.service;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder encoder;

    public UserService(UserRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Transactional
    public User register(String email, String rawPassword) {
        if (repository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException(email);
        }
        return repository.save(new User(email, encoder.encode(rawPassword)));
    }
}
```

- [ ] **Step 5: Rodar e verificar que passa**

Run: `mvn -q test -Dtest=UserServiceTest`
Expected: PASS (2 testes).

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/gazeus/clippercreator/service src/test/java/com/gazeus/clippercreator/service
git commit -m "feat: UserService com cadastro BCrypt e e-mail único"
```

---

### Task 5: Spring Security (UserDetailsService + filter chain + BCrypt)

**Files:**
- Create: `src/main/java/com/gazeus/clippercreator/config/SecurityConfig.java`
- Modify: `src/main/java/com/gazeus/clippercreator/service/UserService.java` (implementar `UserDetailsService`)
- Test: `src/test/java/com/gazeus/clippercreator/controller/SecurityIntegrationTest.java`

- [ ] **Step 1: Escrever o teste de segurança (falha)**

```java
package com.gazeus.clippercreator.controller;

import com.gazeus.clippercreator.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserService userService;

    @BeforeEach
    void seedUser() {
        userService.register("login@example.com", "secret123");
    }

    @Test
    void anonymousIsRedirectedToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void validCredentialsAuthenticate() throws Exception {
        mockMvc.perform(formLogin("/login").user("login@example.com").password("secret123"))
                .andExpect(authenticated());
    }

    @Test
    void invalidCredentialsFail() throws Exception {
        mockMvc.perform(formLogin("/login").user("login@example.com").password("wrong"))
                .andExpect(unauthenticated());
    }
}
```

> Nota: `seedUser` roda dentro do contexto de teste (H2, `create-drop` por classe). Como cada método compartilha o mesmo contexto, e o e-mail é único, mantenha apenas um registro por execução — o H2 é recriado entre classes de teste, não entre métodos. Para evitar colisão de e-mail duplicado entre métodos, o `@BeforeEach` é tolerante: ignore `EmailAlreadyUsedException` (ver Step 2).

- [ ] **Step 2: Ajustar o `seedUser` para ser idempotente**

Substitua o corpo de `seedUser` no teste acima por:

```java
    @BeforeEach
    void seedUser() {
        try {
            userService.register("login@example.com", "secret123");
        } catch (Exception ignored) {
            // já existe nesta execução de contexto
        }
    }
```

- [ ] **Step 3: Rodar e verificar que falha**

Run: `mvn -q test -Dtest=SecurityIntegrationTest`
Expected: FAIL — sem `SecurityConfig`/`UserDetailsService`, login por formulário em `/login` com nossos usuários não funciona (e `/` não está mapeado ainda; foco aqui é o comportamento de auth).

- [ ] **Step 4: Fazer `UserService` implementar `UserDetailsService`**

Edite `src/main/java/com/gazeus/clippercreator/service/UserService.java` — adicione imports e o método:

```java
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
```

Altere a declaração da classe para:

```java
public class UserService implements UserDetailsService {
```

E adicione o método (mantendo o `register` existente):

```java
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = repository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + email));
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .authorities("ROLE_USER")
                .build();
    }
```

- [ ] **Step 5: Criar `SecurityConfig`** `src/main/java/com/gazeus/clippercreator/config/SecurityConfig.java`

```java
package com.gazeus.clippercreator.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // JSP views render via an internal FORWARD dispatch to /WEB-INF/jsp/*.jsp.
                // Spring Security 6 authorizes ALL dispatcher types by default, so without
                // permitting FORWARD the JSP render is denied for anonymous users and loops
                // back to /login. (MockMvc does not exercise the real forward, so only the
                // end-to-end smoke test catches this.)
                .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                .requestMatchers("/login", "/register", "/css/**", "/js/**", "/webjars/**").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll());
        return http.build();
    }
}
```

- [ ] **Step 6: Rodar e verificar que passa**

Run: `mvn -q test -Dtest=SecurityIntegrationTest`
Expected: PASS — `anonymousIsRedirectedToLogin` redireciona para `/login`; credenciais válidas autenticam; inválidas não.
(O `loginPageIsPublic` exige a view `/login`, criada na Task 7; se rodar isolado antes disso, ele falha com 500/404. Rode a suíte completa de auth ao final da Task 7.)

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/gazeus/clippercreator/config src/main/java/com/gazeus/clippercreator/service/UserService.java src/test/java/com/gazeus/clippercreator/controller/SecurityIntegrationTest.java
git commit -m "feat: Spring Security com UserDetailsService e BCrypt"
```

---

### Task 6: Layout base JSP + HomeController autenticado

**Files:**
- Create: `src/main/webapp/WEB-INF/jsp/layout/head.jspf`
- Create: `src/main/webapp/WEB-INF/jsp/home.jsp`
- Create: `src/main/java/com/gazeus/clippercreator/controller/HomeController.java`
- Test: `src/test/java/com/gazeus/clippercreator/controller/HomeControllerTest.java`

- [ ] **Step 1: Escrever o teste do controller (falha)**

```java
package com.gazeus.clippercreator.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HomeControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    @WithMockUser(username = "creator@example.com")
    void authenticatedUserSeesHomeView() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("email", "creator@example.com"));
    }
}
```

- [ ] **Step 2: Rodar e verificar que falha**

Run: `mvn -q test -Dtest=HomeControllerTest`
Expected: FAIL — `HomeController` não existe (status 3xx/redirect ou 404).

- [ ] **Step 3: Criar o controller** `src/main/java/com/gazeus/clippercreator/controller/HomeController.java`

```java
package com.gazeus.clippercreator.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Authentication authentication, Model model) {
        model.addAttribute("email", authentication.getName());
        return "home";
    }
}
```

- [ ] **Step 4: Criar o fragmento de head** `src/main/webapp/WEB-INF/jsp/layout/head.jspf`

```jsp
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
<script src="https://code.jquery.com/jquery-3.7.1.min.js"></script>
<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js" defer></script>
```

- [ ] **Step 5: Criar a home** `src/main/webapp/WEB-INF/jsp/home.jsp`

```jsp
<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="pt-br" data-bs-theme="dark">
<head>
    <%@ include file="layout/head.jspf" %>
    <title>Clipper Creator</title>
</head>
<body class="bg-dark text-light">
<nav class="navbar navbar-expand-lg bg-body-tertiary px-3">
    <span class="navbar-brand">🎬 Clipper Creator</span>
    <div class="ms-auto d-flex align-items-center gap-3">
        <span class="text-secondary"><c:out value="${email}"/></span>
        <form action="/logout" method="post" class="m-0">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <button class="btn btn-outline-light btn-sm" type="submit">Sair</button>
        </form>
    </div>
</nav>
<main class="container py-5">
    <h1 class="h3">Bem-vindo</h1>
    <p class="text-secondary">Em breve: importe um vídeo do YouTube e gere clips.</p>
</main>
</body>
</html>
```

- [ ] **Step 6: Rodar e verificar que passa**

Run: `mvn -q test -Dtest=HomeControllerTest`
Expected: PASS (a view não é renderizada em `@WebMvcTest`/MockMvc puro, então o nome da view e o model bastam).

- [ ] **Step 7: Commit**

```bash
git add src/main/java/com/gazeus/clippercreator/controller/HomeController.java src/main/webapp src/test/java/com/gazeus/clippercreator/controller/HomeControllerTest.java
git commit -m "feat: home autenticada + layout base JSP dark"
```

---

### Task 7: Login + Registro (controller + JSPs)

**Files:**
- Create: `src/main/java/com/gazeus/clippercreator/dto/RegisterForm.java`
- Create: `src/main/java/com/gazeus/clippercreator/controller/RegistrationController.java`
- Create: `src/main/webapp/WEB-INF/jsp/login.jsp`
- Create: `src/main/webapp/WEB-INF/jsp/register.jsp`
- Test: `src/test/java/com/gazeus/clippercreator/controller/RegistrationControllerTest.java`

- [ ] **Step 1: Escrever o teste do registro (falha)**

```java
package com.gazeus.clippercreator.controller;

import com.gazeus.clippercreator.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Test
    void registerPageIsPublic() throws Exception {
        mockMvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(view().name("register"));
    }

    @Test
    void registersAndRedirectsToLogin() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", "fresh@example.com")
                        .param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        assertThat(userRepository.existsByEmail("fresh@example.com")).isTrue();
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        mockMvc.perform(post("/register").with(csrf())
                        .param("email", "not-an-email")
                        .param("password", "secret123"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "email"));
    }
}
```

- [ ] **Step 2: Rodar e verificar que falha**

Run: `mvn -q test -Dtest=RegistrationControllerTest`
Expected: FAIL — `RegistrationController`/`RegisterForm` não existem.

- [ ] **Step 3: Criar o form** `src/main/java/com/gazeus/clippercreator/dto/RegisterForm.java`

```java
package com.gazeus.clippercreator.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterForm {

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 6, max = 100)
    private String password;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
```

- [ ] **Step 4: Criar o controller** `src/main/java/com/gazeus/clippercreator/controller/RegistrationController.java`

```java
package com.gazeus.clippercreator.controller;

import com.gazeus.clippercreator.dto.RegisterForm;
import com.gazeus.clippercreator.service.EmailAlreadyUsedException;
import com.gazeus.clippercreator.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class RegistrationController {

    private final UserService userService;

    public RegistrationController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/register")
    public String form(Model model) {
        model.addAttribute("registerForm", new RegisterForm());
        return "register";
    }

    @PostMapping("/register")
    public String submit(@Valid @ModelAttribute("registerForm") RegisterForm form,
                         BindingResult result) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.register(form.getEmail(), form.getPassword());
        } catch (EmailAlreadyUsedException e) {
            result.rejectValue("email", "email.duplicate", "E-mail já cadastrado");
            return "register";
        }
        return "redirect:/login?registered";
    }
}
```

- [ ] **Step 5: Criar a view de login** `src/main/webapp/WEB-INF/jsp/login.jsp`

```jsp
<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="pt-br" data-bs-theme="dark">
<head>
    <%@ include file="layout/head.jspf" %>
    <title>Login — Clipper Creator</title>
</head>
<body class="bg-dark text-light">
<main class="container" style="max-width: 420px; padding-top: 8vh;">
    <h1 class="h3 mb-4">🎬 Entrar</h1>
    <c:if test="${param.registered != null}">
        <div class="alert alert-success">Cadastro concluído. Faça login.</div>
    </c:if>
    <c:if test="${param.error != null}">
        <div class="alert alert-danger">Credenciais inválidas.</div>
    </c:if>
    <c:if test="${param.logout != null}">
        <div class="alert alert-secondary">Você saiu.</div>
    </c:if>
    <form action="/login" method="post">
        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
        <div class="mb-3">
            <label class="form-label">E-mail</label>
            <input type="email" name="username" class="form-control" required autofocus>
        </div>
        <div class="mb-3">
            <label class="form-label">Senha</label>
            <input type="password" name="password" class="form-control" required>
        </div>
        <button class="btn btn-primary w-100" type="submit">Entrar</button>
    </form>
    <p class="mt-3 text-center"><a href="/register">Criar conta</a></p>
</main>
</body>
</html>
```

- [ ] **Step 6: Criar a view de registro** `src/main/webapp/WEB-INF/jsp/register.jsp`

```jsp
<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<!DOCTYPE html>
<html lang="pt-br" data-bs-theme="dark">
<head>
    <%@ include file="layout/head.jspf" %>
    <title>Cadastro — Clipper Creator</title>
</head>
<body class="bg-dark text-light">
<main class="container" style="max-width: 420px; padding-top: 8vh;">
    <h1 class="h3 mb-4">🎬 Criar conta</h1>
    <form:form modelAttribute="registerForm" action="/register" method="post">
        <div class="mb-3">
            <label class="form-label">E-mail</label>
            <form:input path="email" type="email" cssClass="form-control"/>
            <form:errors path="email" cssClass="text-danger small"/>
        </div>
        <div class="mb-3">
            <label class="form-label">Senha (mín. 6)</label>
            <form:password path="password" cssClass="form-control"/>
            <form:errors path="password" cssClass="text-danger small"/>
        </div>
        <button class="btn btn-primary w-100" type="submit">Cadastrar</button>
    </form:form>
    <p class="mt-3 text-center"><a href="/login">Já tenho conta</a></p>
</main>
</body>
</html>
```

> O `<form:form>` injeta o token CSRF automaticamente. O `login.jsp` usa form manual com hidden CSRF.

- [ ] **Step 7: Adicionar a página de login customizada ao Security** — confirme que `SecurityConfig` já tem `.loginPage("/login")` (criado na Task 5). É necessário um controller que sirva a view `/login`. Crie um mapeamento simples adicionando ao `RegistrationController` o método:

```java
    @GetMapping("/login")
    public String login() {
        return "login";
    }
```

- [ ] **Step 8: Rodar e verificar que passa**

Run: `mvn -q test -Dtest=RegistrationControllerTest`
Expected: PASS (3 testes).

- [ ] **Step 9: Rodar a suíte de auth completa**

Run: `mvn -q test -Dtest=SecurityIntegrationTest,RegistrationControllerTest,HomeControllerTest`
Expected: PASS — incluindo `loginPageIsPublic` agora que a view `/login` existe.

- [ ] **Step 10: Commit**

```bash
git add src/main/java/com/gazeus/clippercreator/dto src/main/java/com/gazeus/clippercreator/controller/RegistrationController.java src/main/webapp/WEB-INF/jsp/login.jsp src/main/webapp/WEB-INF/jsp/register.jsp src/test/java/com/gazeus/clippercreator/controller/RegistrationControllerTest.java
git commit -m "feat: cadastro e login com JSP (CSRF, validação, BCrypt)"
```

---

### Task 8: Smoke test manual de ponta a ponta

**Files:** nenhum (validação manual).

- [ ] **Step 1: Garantir MySQL de dev no ar**

Run: `docker compose -f docker-compose.dev.yml up -d`
Expected: container `clipper-mysql-dev` rodando.

- [ ] **Step 2: Subir a aplicação**

Run: `mvn spring-boot:run`
Expected: log "Started ClipperCreatorApplication"; Tomcat na porta 8080.

- [ ] **Step 3: Validar o fluxo no navegador**

1. Abrir `http://localhost:8080/` → redireciona para `/login`.
2. Clicar em "Criar conta", cadastrar `me@example.com` / `secret123` → redireciona para `/login?registered` com alerta verde.
3. Logar com as credenciais → home com "🎬 Clipper Creator", e-mail no canto e botão "Sair".
4. Clicar "Sair" → volta para `/login?logout`.

Expected: todos os passos funcionam; tabela `users` no MySQL contém o registro com hash BCrypt.

- [ ] **Step 4: Rodar a suíte completa**

Run: `mvn -q test`
Expected: BUILD SUCCESS, todos os testes verdes.

- [ ] **Step 5: Commit (se houver ajustes)**

```bash
git add -A
git commit -m "test: smoke manual do fluxo de auth do Plano 1"
```

---

## Self-Review (cobertura do spec — fatia do Plano 1)

- **Auth multi-tenant (Spring Security, BCrypt, self-registration):** Tasks 4–7. ✅ (o `userId` em `Project` e o filtro por dono entram no Plano 2, quando `Project` existe.)
- **MySQL + JPA:** Tasks 1–3, com H2 nos testes. ✅
- **Layout JSP Bootstrap 5 dark, responsivo, sem SPA:** Tasks 6–7. ✅
- **Estrutura de pacotes (`config/model/repository/service/controller/dto`):** criada nas Tasks 1–7. ✅ (pacotes `youtube/ffmpeg/jobs/storage/util` entram nos Planos 2–3.)
- **`ApplicationProperties` (storagePath/ffmpegPath/ytdlpPath/maxConcurrentJobs):** Plano 2 (quando o storage e os jobs surgem). Fora do escopo do Plano 1.

Sem placeholders. Tipos consistentes: `UserService.register(String,String)` e `loadUserByUsername` usados de forma idêntica em testes e controllers; `RegisterForm.email/password` batem com os JSPs e testes.

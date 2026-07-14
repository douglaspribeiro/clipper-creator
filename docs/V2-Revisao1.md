# Ajuste da stack de frontend

## Frontend

A interface da aplicação será renderizada no servidor utilizando:

* JSP;
* JSTL;
* Expression Language;
* Spring MVC;
* Bootstrap 5;
* jQuery;
* JavaScript;
* CSS.

O projeto **não utilizará Thymeleaf, React, Angular ou Vue**.

Estrutura sugerida:

```text
src/main/webapp
├── WEB-INF
│   └── jsp
│       ├── auth
│       │   ├── login.jsp
│       │   ├── register.jsp
│       │   └── forgot-password.jsp
│       ├── dashboard
│       │   └── index.jsp
│       ├── project
│       │   ├── list.jsp
│       │   ├── create.jsp
│       │   ├── edit.jsp
│       │   ├── result.jsp
│       │   └── details.jsp
│       ├── media
│       │   ├── upload.jsp
│       │   └── preview.jsp
│       ├── import
│       │   ├── create.jsp
│       │   ├── details.jsp
│       │   └── history.jsp
│       ├── product
│       │   ├── list.jsp
│       │   └── form.jsp
│       ├── publication
│       │   ├── review.jsp
│       │   ├── status.jsp
│       │   └── metrics.jsp
│       ├── account
│       │   ├── profile.jsp
│       │   ├── social-accounts.jsp
│       │   └── telegram.jsp
│       ├── admin
│       │   ├── users.jsp
│       │   ├── user-details.jsp
│       │   ├── jobs.jsp
│       │   ├── imports.jsp
│       │   └── publications.jsp
│       ├── fragments
│       │   ├── header.jsp
│       │   ├── navbar.jsp
│       │   ├── sidebar.jsp
│       │   ├── footer.jsp
│       │   ├── alerts.jsp
│       │   └── pagination.jsp
│       └── error
│           ├── 403.jsp
│           ├── 404.jsp
│           └── 500.jsp
└── assets
    ├── css
    ├── js
    ├── images
    └── fonts
```

## Configuração das views

Configuração no `application.properties`:

```properties
spring.mvc.view.prefix=/WEB-INF/jsp/
spring.mvc.view.suffix=.jsp
```

Exemplo de controller:

```java
@Controller
@RequestMapping("/projects")
public class VideoProjectController {

    private final VideoProjectService videoProjectService;

    public VideoProjectController(VideoProjectService videoProjectService) {
        this.videoProjectService = videoProjectService;
    }

    @GetMapping
    public String listProjects(
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            Model model
    ) {
        model.addAttribute(
                "projects",
                videoProjectService.findByUser(authenticatedUser.getUserId())
        );

        return "project/list";
    }

    @GetMapping("/{id}")
    public String projectDetails(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
            Model model
    ) {
        model.addAttribute(
                "project",
                videoProjectService.findAccessibleProject(
                        id,
                        authenticatedUser.getUserId()
                )
        );

        return "project/details";
    }
}
```

## Dependências JSP e JSTL

Para aplicações Spring Boot modernas usando Jakarta, utilizar dependências compatíveis com Jakarta Servlet e Jakarta Tags.

Exemplo no Maven:

```xml
<dependency>
    <groupId>org.apache.tomcat.embed</groupId>
    <artifactId>tomcat-embed-jasper</artifactId>
</dependency>

<dependency>
    <groupId>jakarta.servlet.jsp.jstl</groupId>
    <artifactId>jakarta.servlet.jsp.jstl-api</artifactId>
</dependency>

<dependency>
    <groupId>org.glassfish.web</groupId>
    <artifactId>jakarta.servlet.jsp.jstl</artifactId>
</dependency>
```

As versões deverão ser controladas pelo dependency management do Spring Boot sempre que possível.

## Taglibs

No início das páginas JSP:

```jsp
<%@ page contentType="text/html; charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
```

Exemplo de listagem:

```jsp
<c:choose>
    <c:when test="${empty projects}">
        <div class="alert alert-info">
            Nenhum projeto encontrado.
        </div>
    </c:when>

    <c:otherwise>
        <div class="row">
            <c:forEach items="${projects}" var="project">
                <div class="col-md-4 mb-3">
                    <div class="card">
                        <div class="card-body">
                            <h5 class="card-title">
                                <c:out value="${project.name}" />
                            </h5>

                            <p class="card-text">
                                Status:
                                <c:out value="${project.status}" />
                            </p>

                            <a
                                href="${pageContext.request.contextPath}/projects/${project.id}"
                                class="btn btn-primary"
                            >
                                Abrir projeto
                            </a>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>
```

## Feature flags com JSTL

A interface deverá esconder funcionalidades não habilitadas para o usuário.

Exemplo:

```jsp
<c:if test="${features.EXTERNAL_VIDEO_IMPORT}">
    <a
        href="${pageContext.request.contextPath}/imports/new"
        class="btn btn-outline-primary"
    >
        Importar vídeo por URL
    </a>
</c:if>
```

Permissões específicas:

```jsp
<c:if test="${features.TIKTOK_EXTERNAL_IMPORT}">
    <option value="TIKTOK">TikTok</option>
</c:if>

<c:if test="${features.KWAI_EXTERNAL_IMPORT}">
    <option value="KWAI">Kwai</option>
</c:if>

<c:if test="${features.INSTAGRAM_EXTERNAL_IMPORT}">
    <option value="INSTAGRAM">Instagram</option>
</c:if>
```

O backend continuará validando as permissões independentemente da interface.

## Formulários

Os formulários poderão utilizar Spring Form Tags.

```jsp
<form:form
    method="post"
    action="${pageContext.request.contextPath}/projects"
    modelAttribute="projectForm"
>
    <div class="mb-3">
        <form:label path="name" cssClass="form-label">
            Nome do projeto
        </form:label>

        <form:input
            path="name"
            cssClass="form-control"
            maxlength="150"
        />

        <form:errors
            path="name"
            cssClass="text-danger"
        />
    </div>

    <button type="submit" class="btn btn-primary">
        Criar projeto
    </button>
</form:form>
```

## CSRF

Todos os formulários com alteração de dados deverão incluir o token CSRF.

Com Spring Form Tags, o token poderá ser adicionado automaticamente conforme a configuração do Spring Security.

Para requisições AJAX:

```jsp
<meta name="_csrf" content="${_csrf.token}" />
<meta name="_csrf_header" content="${_csrf.headerName}" />
```

JavaScript:

```javascript
const csrfToken = document
    .querySelector('meta[name="_csrf"]')
    .getAttribute('content');

const csrfHeader = document
    .querySelector('meta[name="_csrf_header"]')
    .getAttribute('content');

fetch('/api/projects/1/render', {
    method: 'POST',
    headers: {
        [csrfHeader]: csrfToken,
        'Content-Type': 'application/json'
    }
});
```

## Upload de arquivos

A página JSP exibirá:

* seleção do arquivo;
* informações do formato;
* barra de progresso;
* status da validação;
* preview do vídeo;
* mensagens de erro.

O envio deverá ser realizado com JavaScript para permitir acompanhamento do progresso.

```javascript
const xhr = new XMLHttpRequest();

xhr.upload.addEventListener('progress', event => {
    if (!event.lengthComputable) {
        return;
    }

    const progress = Math.round(
        event.loaded * 100 / event.total
    );

    document
        .querySelector('#uploadProgress')
        .style.width = `${progress}%`;
});

xhr.open('POST', '/api/media/upload');
xhr.setRequestHeader(csrfHeader, csrfToken);
xhr.send(formData);
```

## Acompanhamento de jobs

As telas JSP poderão consultar o status por polling.

```javascript
async function updateRenderStatus(jobId) {
    const response = await fetch(`/api/render-jobs/${jobId}`);

    if (!response.ok) {
        throw new Error('Não foi possível consultar o processamento.');
    }

    const job = await response.json();

    document.querySelector('#jobStatus').textContent = job.status;
    document.querySelector('#jobProgress').style.width =
        `${job.progressPercentage}%`;

    if (!['COMPLETED', 'FAILED', 'CANCELLED'].includes(job.status)) {
        window.setTimeout(
            () => updateRenderStatus(jobId),
            3000
        );
    }
}
```

Não será necessário utilizar WebSocket no MVP.

## Fragmentos reutilizáveis

Os elementos comuns serão incluídos por JSP.

```jsp
<jsp:include page="/WEB-INF/jsp/fragments/header.jsp" />
<jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp" />
<jsp:include page="/WEB-INF/jsp/fragments/sidebar.jsp" />
```

Ao final:

```jsp
<jsp:include page="/WEB-INF/jsp/fragments/footer.jsp" />
```

Os fragmentos poderão receber informações por atributos de request ou model.

## Layout

O projeto poderá utilizar uma página base por composição de fragments, sem necessidade de template engine adicional.

Estrutura comum:

```jsp
<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <jsp:include page="/WEB-INF/jsp/fragments/head.jsp" />
</head>
<body>
    <jsp:include page="/WEB-INF/jsp/fragments/navbar.jsp" />

    <div class="container-fluid">
        <div class="row">
            <jsp:include page="/WEB-INF/jsp/fragments/sidebar.jsp" />

            <main class="col">
                <jsp:include page="/WEB-INF/jsp/fragments/alerts.jsp" />

                <!-- Conteúdo específico da tela -->
            </main>
        </div>
    </div>

    <jsp:include page="/WEB-INF/jsp/fragments/footer.jsp" />
</body>
</html>
```

## Empacotamento

Como a aplicação utiliza JSP, o projeto deverá ser empacotado como:

```xml
<packaging>war</packaging>
```

Classe principal:

```java
@SpringBootApplication
public class VideoPlatformApplication
        extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(
                VideoPlatformApplication.class,
                args
        );
    }

    @Override
    protected SpringApplicationBuilder configure(
            SpringApplicationBuilder application
    ) {
        return application.sources(
                VideoPlatformApplication.class
        );
    }
}
```

O WAR poderá ser executado:

* com Tomcat embarcado;
* como arquivo executável;
* ou implantado em um Tomcat externo.

Para o Docker do projeto, será preferível executar o WAR com o servidor embarcado, sem depender de uma instalação externa do Tomcat.

## Docker

A imagem da aplicação deverá conter o WAR gerado:

```dockerfile
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY target/video-platform.war app.war

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.war"]
```

O worker poderá utilizar a mesma aplicação, com FFmpeg instalado e profile específico.

## Arquitetura final do frontend

```text
JSP + JSTL
    ↓
Spring MVC Controllers
    ↓
Services
    ↓
Repositories e integrações
```

As páginas JSP serão responsáveis apenas por apresentação.

Regras de negócio, validação de permissões, importação, publicação e processamento permanecerão no backend.

## Stack consolidada

```text
Backend
- Java
- Spring Boot
- Spring MVC
- Spring Security
- Spring Data JPA
- Hibernate
- MySQL
- Flyway
- FFmpeg

Frontend
- JSP
- JSTL
- Spring Form Tags
- Expression Language
- Bootstrap 5
- jQuery
- JavaScript
- CSS

Infraestrutura
- Docker
- Docker Compose
- Nginx
- Storage compatível com S3
```

Não haverá qualquer dependência ou utilização de Thymeleaf no projeto.

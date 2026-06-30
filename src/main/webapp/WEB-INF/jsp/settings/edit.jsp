<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<!DOCTYPE html>
<html lang="pt-br" data-bs-theme="dark">
<head>
    <%@ include file="../layout/head.jspf" %>
    <title>Configuracoes - Clipper Creator</title>
</head>
<body class="bg-dark text-light">
<nav class="navbar navbar-expand-lg bg-body-tertiary px-3">
    <a class="navbar-brand" href="/">Clipper Creator</a>
    <div class="ms-auto d-flex align-items-center gap-3">
        <c:if test="${superAdmin}">
            <a class="btn btn-outline-warning btn-sm" href="/admin">Super Admin</a>
        </c:if>
        <a class="btn btn-outline-light btn-sm" href="/">Projetos</a>
        <span class="text-secondary"><c:out value="${email}"/></span>
        <form action="/logout" method="post" class="m-0">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <button class="btn btn-outline-light btn-sm" type="submit">Sair</button>
        </form>
    </div>
</nav>
<main class="container py-4">
    <h1 class="h3 mb-3">Configuracoes</h1>
    <c:if test="${settingsUpdated}">
        <div class="alert alert-success">Configuracoes salvas.</div>
    </c:if>
    <c:if test="${youtubeConnected}">
        <div class="alert alert-success">YouTube conectado para uploads.</div>
    </c:if>
    <c:if test="${not empty youtubeOAuthError}">
        <div class="alert alert-danger"><c:out value="${youtubeOAuthError}"/></div>
    </c:if>
    <form:form action="/settings" method="post" modelAttribute="settingsForm" cssClass="d-grid gap-4">
        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>

        <section class="border rounded p-3">
            <h2 class="h5 mb-3">Download do YouTube</h2>
            <label class="form-label" for="downloadQuality">Qualidade padrao</label>
            <form:select path="downloadQuality" cssClass="form-select" id="downloadQuality">
                <form:options items="${downloadQualities}" itemLabel="label"/>
            </form:select>
            <form:errors path="downloadQuality" cssClass="text-danger small"/>
            <div class="form-text">1080p gera arquivos maiores e pode demorar mais.</div>
        </section>

        <section class="border rounded p-3">
            <h2 class="h5 mb-3">Redes sociais</h2>
            <div class="row g-3">
                <div class="col-lg-4">
                    <div class="border rounded p-3 h-100">
                        <div class="form-check form-switch mb-2">
                            <form:checkbox path="instagramEnabled" cssClass="form-check-input" id="instagramEnabled"/>
                            <label class="form-check-label" for="instagramEnabled">Instagram</label>
                        </div>
                        <label class="form-label" for="instagramDisplayName">Perfil</label>
                        <form:input path="instagramDisplayName" cssClass="form-control" id="instagramDisplayName" maxlength="120"/>
                        <form:errors path="instagramDisplayName" cssClass="text-danger small"/>
                    </div>
                </div>
                <div class="col-lg-4">
                    <div class="border rounded p-3 h-100">
                        <div class="form-check form-switch mb-2">
                            <form:checkbox path="youtubeEnabled" cssClass="form-check-input" id="youtubeEnabled"/>
                            <label class="form-check-label" for="youtubeEnabled">YouTube</label>
                        </div>
                        <label class="form-label" for="youtubeDisplayName">Canal</label>
                        <form:input path="youtubeDisplayName" cssClass="form-control" id="youtubeDisplayName" maxlength="120"/>
                        <form:errors path="youtubeDisplayName" cssClass="text-danger small"/>
                        <label class="form-label mt-3" for="youtubeClientId">Client ID</label>
                        <form:input path="youtubeClientId" cssClass="form-control" id="youtubeClientId" maxlength="512"/>
                        <form:errors path="youtubeClientId" cssClass="text-danger small"/>
                        <label class="form-label mt-3" for="youtubeClientSecret">Client Secret</label>
                        <form:password path="youtubeClientSecret"
                                       cssClass="form-control"
                                       id="youtubeClientSecret"
                                       maxlength="512"
                                       placeholder="Deixe vazio para manter o atual"/>
                        <form:errors path="youtubeClientSecret" cssClass="text-danger small"/>
                        <div class="mt-3">
                            <c:choose>
                                <c:when test="${youtubeOAuthConfigured}">
                                    <a class="btn btn-outline-info btn-sm" href="/settings/youtube/connect">
                                        ${youtubeConnected ? 'Reconectar YouTube' : 'Conectar YouTube'}
                                    </a>
                                </c:when>
                                <c:otherwise>
                                    <div class="small text-warning">Salve Client ID e Client Secret para conectar.</div>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </div>
                </div>
                <div class="col-lg-4">
                    <div class="border rounded p-3 h-100">
                        <div class="form-check form-switch mb-2">
                            <form:checkbox path="tiktokEnabled" cssClass="form-check-input" id="tiktokEnabled"/>
                            <label class="form-check-label" for="tiktokEnabled">TikTok</label>
                        </div>
                        <label class="form-label" for="tiktokDisplayName">Perfil</label>
                        <form:input path="tiktokDisplayName" cssClass="form-control" id="tiktokDisplayName" maxlength="120"/>
                        <form:errors path="tiktokDisplayName" cssClass="text-danger small"/>
                    </div>
                </div>
            </div>
            <div class="form-text mt-3">A conexao com OAuth e envio automatico entra na proxima etapa da publicacao.</div>
        </section>

        <div>
            <button class="btn btn-primary" type="submit">Salvar configuracoes</button>
        </div>
    </form:form>
</main>
</body>
</html>

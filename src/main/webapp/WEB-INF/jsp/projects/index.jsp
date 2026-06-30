<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<!DOCTYPE html>
<html lang="pt-br" data-bs-theme="dark">
<head>
    <%@ include file="../layout/head.jspf" %>
    <title>Clipper Creator</title>
</head>
<body class="bg-dark text-light">
<nav class="navbar navbar-expand-lg bg-body-tertiary px-3">
    <a class="navbar-brand" href="/">Clipper Creator</a>
    <div class="ms-auto d-flex align-items-center gap-3">
        <c:if test="${superAdmin}">
            <a class="btn btn-outline-warning btn-sm" href="/admin">Super Admin</a>
        </c:if>
        <a class="btn btn-outline-light btn-sm" href="/settings">Configuracoes</a>
        <span class="text-secondary"><c:out value="${email}"/></span>
        <form action="/logout" method="post" class="m-0">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <button class="btn btn-outline-light btn-sm" type="submit">Sair</button>
        </form>
    </div>
</nav>
<main class="container py-4">
    <div class="row g-4">
        <section class="col-lg-5">
            <h1 class="h3 mb-3">Importar video do YouTube</h1>
            <form:form action="/projects" method="post" modelAttribute="projectForm" cssClass="d-grid gap-3">
                <div>
                    <label class="form-label" for="title">Titulo do projeto</label>
                    <form:input path="title" cssClass="form-control" id="title" maxlength="120"/>
                    <form:errors path="title" cssClass="text-danger small"/>
                </div>
                <div>
                    <label class="form-label" for="youtubeUrl">Link do YouTube</label>
                    <form:input path="youtubeUrl" cssClass="form-control" id="youtubeUrl" maxlength="2048"/>
                    <form:errors path="youtubeUrl" cssClass="text-danger small"/>
                </div>
                <button class="btn btn-primary" type="submit">Criar projeto</button>
            </form:form>
        </section>

        <section class="col-lg-7">
            <div class="d-flex align-items-center justify-content-between mb-3">
                <h2 class="h4 m-0">Projetos</h2>
                <span class="badge text-bg-secondary">${projects.size()}</span>
            </div>
            <c:choose>
                <c:when test="${empty projects}">
                    <div class="border rounded p-4 text-secondary">
                        Nenhum projeto criado ainda.
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="list-group">
                        <c:forEach items="${projects}" var="project">
                            <a class="list-group-item list-group-item-action d-flex justify-content-between gap-3"
                               href="/projects/${project.id}">
                                <span>
                                    <strong><c:out value="${project.title}"/></strong>
                                    <span class="d-block small text-secondary text-truncate">
                                        <c:out value="${project.youtubeUrl}"/>
                                    </span>
                                </span>
                                <span class="badge text-bg-info align-self-start"><c:out value="${project.status}"/></span>
                            </a>
                        </c:forEach>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </div>
</main>
</body>
</html>

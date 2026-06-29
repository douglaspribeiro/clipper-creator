<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<!DOCTYPE html>
<html lang="pt-br" data-bs-theme="dark">
<head>
    <%@ include file="../layout/head.jspf" %>
    <title><c:out value="${project.title}"/> - Clipper Creator</title>
</head>
<body class="bg-dark text-light">
<nav class="navbar navbar-expand-lg bg-body-tertiary px-3">
    <a class="navbar-brand" href="/">Clipper Creator</a>
    <div class="ms-auto d-flex align-items-center gap-3">
        <span class="text-secondary"><c:out value="${email}"/></span>
        <form action="/logout" method="post" class="m-0">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <button class="btn btn-outline-light btn-sm" type="submit">Sair</button>
        </form>
    </div>
</nav>
<main class="container py-4">
    <a class="btn btn-outline-light btn-sm mb-3" href="/">Voltar</a>
    <div class="d-flex align-items-start justify-content-between gap-3 mb-3">
        <div>
            <h1 class="h3 mb-1"><c:out value="${project.title}"/></h1>
            <a class="text-info" href="${project.youtubeUrl}" target="_blank" rel="noopener">
                <c:out value="${project.youtubeUrl}"/>
            </a>
        </div>
        <span class="badge text-bg-info"><c:out value="${project.status}"/></span>
    </div>
    <div class="mb-3 small text-secondary">
        Arquivo original: <c:out value="${project.sourceFileStatus}"/>
    </div>
    <div class="row g-4">
        <section class="col-lg-8">
            <div class="ratio ratio-16x9 bg-black rounded overflow-hidden">
                <iframe id="youtube-player"
                        src="${youtubeEmbedUrl}"
                        title="YouTube player"
                        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                        allowfullscreen></iframe>
            </div>
            <div class="d-flex gap-2 mt-3">
                <button class="btn btn-outline-light btn-sm" type="button" data-fill-current-time="startSeconds">
                    Marcar inicio
                </button>
                <button class="btn btn-outline-light btn-sm" type="button" data-fill-current-time="endSeconds">
                    Marcar fim
                </button>
            </div>
        </section>

        <section class="col-lg-4">
            <h2 class="h5 mb-3">Novo trecho</h2>
            <form:form action="/projects/${project.id}/clips" method="post" modelAttribute="clipForm" cssClass="d-grid gap-3">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                <div>
                    <label class="form-label" for="clipTitle">Nome do clip</label>
                    <form:input path="title" cssClass="form-control" id="clipTitle" maxlength="120"/>
                    <form:errors path="title" cssClass="text-danger small"/>
                </div>
                <div>
                    <label class="form-label" for="description">Descricao</label>
                    <form:textarea path="description" cssClass="form-control" id="description" rows="3" maxlength="4000"/>
                    <form:errors path="description" cssClass="text-danger small"/>
                </div>
                <div>
                    <label class="form-label" for="editingTips">Dicas de edicao</label>
                    <form:textarea path="editingTips" cssClass="form-control" id="editingTips" rows="3" maxlength="4000"/>
                    <form:errors path="editingTips" cssClass="text-danger small"/>
                </div>
                <div class="row g-2">
                    <div class="col">
                        <label class="form-label" for="startSeconds">Inicio (s)</label>
                        <form:input path="startSeconds" type="number" min="0" cssClass="form-control" id="startSeconds"/>
                        <form:errors path="startSeconds" cssClass="text-danger small"/>
                    </div>
                    <div class="col">
                        <label class="form-label" for="endSeconds">Fim (s)</label>
                        <form:input path="endSeconds" type="number" min="1" cssClass="form-control" id="endSeconds"/>
                        <form:errors path="endSeconds" cssClass="text-danger small"/>
                    </div>
                </div>
                <form:errors path="*" cssClass="text-danger small"/>
                <button class="btn btn-primary" type="submit">Adicionar trecho</button>
            </form:form>
        </section>
    </div>

    <section class="mt-4">
        <div class="d-flex align-items-center justify-content-between mb-3">
            <h2 class="h5 m-0">Trechos marcados</h2>
            <span class="badge text-bg-secondary">${clips.size()}</span>
        </div>
        <c:choose>
            <c:when test="${empty clips}">
                <div class="border rounded p-4 text-secondary">
                    Nenhum trecho marcado ainda.
                </div>
            </c:when>
            <c:otherwise>
                <div class="table-responsive">
                    <table class="table table-dark table-striped align-middle">
                        <thead>
                        <tr>
                            <th>Nome</th>
                            <th>Descricao</th>
                            <th>Dicas</th>
                            <th>Inicio</th>
                            <th>Fim</th>
                            <th>Status</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach items="${clips}" var="clip">
                            <tr>
                                <td><c:out value="${clip.title}"/></td>
                                <td class="small text-secondary"><c:out value="${clip.description}"/></td>
                                <td class="small text-secondary"><c:out value="${clip.editingTips}"/></td>
                                <td><c:out value="${clip.startSeconds}"/>s</td>
                                <td><c:out value="${clip.endSeconds}"/>s</td>
                                <td><span class="badge text-bg-secondary"><c:out value="${clip.status}"/></span></td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</main>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
    let player;

    function onYouTubeIframeAPIReady() {
        player = new YT.Player('youtube-player');
    }

    document.querySelectorAll('[data-fill-current-time]').forEach((button) => {
        button.addEventListener('click', () => {
            if (!player || typeof player.getCurrentTime !== 'function') {
                return;
            }
            const field = document.getElementById(button.dataset.fillCurrentTime);
            field.value = Math.floor(player.getCurrentTime());
        });
    });
</script>
</body>
</html>

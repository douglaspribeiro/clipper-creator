<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="pt-br" data-bs-theme="dark">
<head>
    <%@ include file="../layout/head.jspf" %>
    <title>Super Admin - Clipper Creator</title>
</head>
<body class="bg-dark text-light">
<nav class="navbar navbar-expand-lg bg-body-tertiary px-3">
    <a class="navbar-brand" href="/">Clipper Creator</a>
    <div class="ms-auto d-flex align-items-center gap-3">
        <a class="btn btn-outline-light btn-sm" href="/">Projetos</a>
        <a class="btn btn-outline-light btn-sm" href="/settings">Configuracoes</a>
        <form action="/logout" method="post" class="m-0">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <button class="btn btn-outline-light btn-sm" type="submit">Sair</button>
        </form>
    </div>
</nav>
<main class="container py-4">
    <h1 class="h3 mb-3">Super Admin</h1>

    <c:if test="${cleanupResult != null}">
        <div class="alert alert-success">
            Limpeza finalizada:
            <strong>${cleanupResult.filesDeleted}</strong> arquivo(s) removido(s),
            <strong>${cleanupResult.projectsCleaned}</strong> live(s) limpa(s),
            <strong>${cleanupResult.clipsCleaned}</strong> clip(s) expirado(s).
            <c:if test="${cleanupResult.failures > 0}">
                Falhas: <strong>${cleanupResult.failures}</strong>.
            </c:if>
        </div>
    </c:if>

    <section class="border rounded p-3">
        <div class="d-flex align-items-start justify-content-between gap-3">
            <div>
                <h2 class="h5 mb-1">Videos e fontes elegiveis</h2>
                <div class="small text-secondary">
                    Remove lives marcadas para limpeza, fontes parciais, clips gerados ha mais de 3 dias e arquivos orfaos.
                </div>
            </div>
            <form action="/admin/cleanup-videos" method="post" class="m-0">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                <button class="btn btn-danger" type="submit">Limpar videos</button>
            </form>
        </div>
    </section>
</main>
</body>
</html>

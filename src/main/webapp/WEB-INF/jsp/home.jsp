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

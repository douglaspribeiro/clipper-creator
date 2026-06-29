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

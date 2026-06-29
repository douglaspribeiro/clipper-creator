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

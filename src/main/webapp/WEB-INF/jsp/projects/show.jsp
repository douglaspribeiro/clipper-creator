<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="form" uri="http://www.springframework.org/tags/form" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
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
    <c:set var="sourcePreviewUrl" value=""/>
    <c:if test="${sourcePreviewAvailable}">
        <c:set var="sourcePreviewUrl" value="/projects/${project.id}/source/watch"/>
    </c:if>
    <c:if test="${empty sourcePreviewUrl}">
        <c:forEach items="${clips}" var="availableClip">
            <c:if test="${empty sourcePreviewUrl and availableClip.status == 'READY'}">
                <c:set var="sourcePreviewUrl" value="/projects/${project.id}/clips/${availableClip.id}/watch"/>
            </c:if>
        </c:forEach>
    </c:if>
    <c:if test="${generated}">
        <div class="alert alert-success">Clips gerados. O arquivo original foi marcado como elegivel para limpeza.</div>
    </c:if>
    <c:if test="${generationQueued}">
        <div class="alert alert-info"><c:out value="${generationMessage}"/></div>
    </c:if>
    <c:if test="${not empty generationError}">
        <div class="alert alert-danger"><c:out value="${generationError}"/></div>
    </c:if>
    <c:if test="${clipUpdated}">
        <div class="alert alert-success">Trecho atualizado.</div>
    </c:if>
    <c:if test="${clipKept}">
        <div class="alert alert-success">Clip mantido.</div>
    </c:if>
    <c:if test="${clipFileDeleted}">
        <div class="alert alert-warning">Arquivo do clip apagado. O trecho pode ser gerado novamente.</div>
    </c:if>
    <c:if test="${clipDeleted}">
        <div class="alert alert-warning">Trecho excluido.</div>
    </c:if>
    <c:if test="${geminiImported}">
        <div class="alert alert-success">${geminiImportedCount} item(ns) importado(s) do Gemini.</div>
    </c:if>
    <c:if test="${projectUpdated}">
        <div class="alert alert-success">Projeto atualizado.</div>
    </c:if>
    <c:if test="${verticalUpdated}">
        <div class="alert alert-success">Layout vertical salvo para este projeto.</div>
    </c:if>
    <c:if test="${verticalGlobalUpdated}">
        <div class="alert alert-success">Layout vertical salvo neste projeto e como seu padrao.</div>
    </c:if>
    <c:if test="${clipVerticalUpdated}">
        <div class="alert alert-success">Layout vertical salvo apenas para o clip selecionado.</div>
    </c:if>
    <c:if test="${clipVerticalRegenerated}">
        <div class="alert alert-success">Vertical do clip regerado sem refazer o horizontal.</div>
    </c:if>
    <c:if test="${not empty socialPostPending}">
        <div class="alert alert-info">Publicacao para <c:out value="${socialPostPending}"/> preparada. O envio automatico entra na proxima etapa.</div>
    </c:if>
    <c:if test="${not empty socialPostSuccess}">
        <div class="alert alert-success"><c:out value="${socialPostSuccess}"/></div>
    </c:if>
    <c:if test="${not empty socialPostError}">
        <div class="alert alert-danger"><c:out value="${socialPostError}"/></div>
    </c:if>
    <section class="border rounded p-3 mb-4">
        <h2 class="h5 mb-3">Dados do projeto</h2>
        <form:form action="/projects/${project.id}/edit" method="post" modelAttribute="projectEditForm" cssClass="d-grid gap-3">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <div>
                <label class="form-label" for="projectTitle">Nome do projeto</label>
                <form:input path="title" cssClass="form-control" id="projectTitle" maxlength="120"/>
                <form:errors path="title" cssClass="text-danger small"/>
            </div>
            <div>
                <label class="form-label" for="projectYoutubeUrl">Link do YouTube</label>
                <form:input path="youtubeUrl" cssClass="form-control" id="projectYoutubeUrl" maxlength="2048"/>
                <form:errors path="youtubeUrl" cssClass="text-danger small"/>
            </div>
            <div>
                <button class="btn btn-outline-info btn-sm" type="submit">Salvar projeto</button>
            </div>
        </form:form>
    </section>
    <section class="border rounded p-3 mb-4">
        <div class="d-flex align-items-start justify-content-between gap-3 mb-3">
            <div>
                <h2 class="h5 mb-1">Gemini para cortes</h2>
                <div class="small text-secondary">Copie o prompt, cole no Gemini junto com a analise da live e depois importe o JSON retornado.</div>
            </div>
            <button class="btn btn-outline-info btn-sm" type="button" id="copyGeminiPrompt">Copiar prompt</button>
        </div>
        <div class="row g-3">
            <div class="col-lg-6">
                <label class="form-label" for="geminiPrompt">Prompt para copiar</label>
                <textarea class="form-control font-monospace small" id="geminiPrompt" rows="14" readonly><c:out value="${geminiPrompt}"/></textarea>
            </div>
            <div class="col-lg-6">
                <form:form action="/projects/${project.id}/gemini-import" method="post" modelAttribute="geminiImportForm" cssClass="d-grid gap-3">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                    <div>
                        <label class="form-label" for="geminiJson">JSON retornado pelo Gemini</label>
                        <form:textarea path="json" cssClass="form-control font-monospace small" id="geminiJson" rows="14"/>
                        <form:errors path="json" cssClass="text-danger small"/>
                        <form:errors path="*" cssClass="text-danger small"/>
                    </div>
                    <div>
                        <button class="btn btn-primary btn-sm" type="submit">Importar cortes e colecoes</button>
                    </div>
                </form:form>
            </div>
        </div>
    </section>
    <section class="border rounded p-3 mb-4">
        <div class="d-flex align-items-start justify-content-between gap-3 mb-3">
            <div>
                <h2 class="h5 mb-1">Video vertical</h2>
                <div class="small text-secondary">Formato 9:16 com video principal e camera.</div>
            </div>
            <span class="badge ${project.verticalEnabled ? 'text-bg-success' : 'text-bg-secondary'}">
                ${project.verticalEnabled ? 'Ativo' : 'Desligado'}
            </span>
        </div>
        <form:form action="/projects/${project.id}/vertical" method="post" modelAttribute="verticalLayerForm" cssClass="d-grid gap-3">
            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
            <form:hidden path="layersJson" id="layersJson"/>
            <div class="form-check form-switch">
                <form:checkbox path="verticalEnabled" cssClass="form-check-input" id="verticalEnabled"/>
                <label class="form-check-label" for="verticalEnabled">Gerar clips verticais</label>
            </div>
            <div class="row g-3">
                <div class="col-lg-7">
                    <div class="border rounded p-3 h-100">
                        <div class="d-flex align-items-center justify-content-between gap-2 mb-2">
                            <h3 class="h6 mb-0">Captura no horizontal</h3>
                            <div class="d-flex align-items-center gap-2">
                                <span class="badge text-bg-secondary" id="activeSourceLayerName">Principal</span>
                                <button class="btn btn-outline-info btn-sm" type="button" id="copyPreviewFrameButton">
                                    Usar frame atual do vídeo
                                </button>
                            </div>
                        </div>
                        <div class="bg-black rounded position-relative overflow-hidden" id="sourceFrame" style="aspect-ratio: 16 / 9;">
                            <c:if test="${not empty sourcePreviewUrl}">
                                <video class="w-100 h-100"
                                       muted
                                       playsinline
                                       preload="metadata"
                                       src="${sourcePreviewUrl}"
                                       style="object-fit: cover;"></video>
                            </c:if>
                            <div class="position-absolute top-0 start-0 w-100 h-100" id="sourceInteractionSurface" style="z-index: 2;"></div>
                            <div class="position-absolute border border-warning bg-warning bg-opacity-25"
                                 id="sourceSelection" style="z-index: 3; pointer-events: none;"></div>
                        </div>
                        <div class="small text-secondary mt-2">
                            Arraste no frame para definir a area capturada pelo layer selecionado.
                            <span id="previewFrameStatus"></span>
                        </div>
                    </div>
                </div>
                <div class="col-lg-5">
                    <div class="border rounded p-3 h-100">
                        <div class="d-flex align-items-center justify-content-between gap-2 mb-2">
                            <h3 class="h6 mb-0">Preview vertical</h3>
                            <span class="badge text-bg-secondary" id="activeTargetLayerName">Principal</span>
                        </div>
                        <div class="bg-black rounded mx-auto position-relative overflow-hidden" id="targetFrame" style="aspect-ratio: 9 / 16; max-height: 420px;">
                        </div>
                    </div>
                </div>
            </div>
            <div class="row g-3">
                <div class="col-lg-4">
                    <div class="border rounded p-3 h-100">
                        <div class="d-flex align-items-center justify-content-between gap-2 mb-3">
                            <h3 class="h6 mb-0">Layers</h3>
                            <button class="btn btn-outline-info btn-sm" type="button" id="addLayerButton">+</button>
                        </div>
                        <div class="list-group" id="layerList"></div>
                    </div>
                </div>
                <div class="col-lg-8">
                    <div class="d-flex flex-wrap gap-2 mb-3">
                        <button class="btn btn-outline-light btn-sm" type="button" data-vertical-preset="full">Principal cheio</button>
                        <button class="btn btn-outline-light btn-sm" type="button" data-vertical-preset="camera-bottom">Camera embaixo</button>
                        <button class="btn btn-outline-light btn-sm" type="button" data-vertical-preset="split">Dividido</button>
                    </div>
                    <div class="row g-3">
                        <div class="col-md-6">
                            <div class="border rounded p-3 h-100">
                                <h3 class="h6">Origem horizontal</h3>
                                <div class="row g-2">
                                    <div class="col-6">
                                        <label class="form-label" for="sourceX">Esquerda %</label>
                                        <input class="form-control" id="sourceX" type="number" min="0" max="100">
                                    </div>
                                    <div class="col-6">
                                        <label class="form-label" for="sourceY">Topo %</label>
                                        <input class="form-control" id="sourceY" type="number" min="0" max="100">
                                    </div>
                                    <div class="col-6">
                                        <label class="form-label" for="sourceWidth">Largura %</label>
                                        <input class="form-control" id="sourceWidth" type="number" min="1" max="100">
                                    </div>
                                    <div class="col-6">
                                        <label class="form-label" for="sourceHeight">Altura %</label>
                                        <input class="form-control" id="sourceHeight" type="number" min="1" max="100">
                                    </div>
                                </div>
                            </div>
                        </div>
                        <div class="col-md-6">
                            <div class="border rounded p-3 h-100">
                                <h3 class="h6">Destino vertical</h3>
                                <div class="row g-2">
                                    <div class="col-6">
                                        <label class="form-label" for="targetX">Esquerda %</label>
                                        <input class="form-control" id="targetX" type="number" min="0" max="100">
                                    </div>
                                    <div class="col-6">
                                        <label class="form-label" for="targetY">Topo %</label>
                                        <input class="form-control" id="targetY" type="number" min="0" max="100">
                                    </div>
                                    <div class="col-6">
                                        <label class="form-label" for="targetWidth">Largura %</label>
                                        <input class="form-control" id="targetWidth" type="number" min="1" max="100">
                                    </div>
                                    <div class="col-6">
                                        <label class="form-label" for="targetHeight">Altura %</label>
                                        <input class="form-control" id="targetHeight" type="number" min="1" max="100">
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                    <div class="d-none">
                        <form:input path="mainX" type="number" id="mainX"/>
                        <form:input path="mainY" type="number" id="mainY"/>
                        <form:input path="mainWidth" type="number" id="mainWidth"/>
                        <form:input path="mainHeight" type="number" id="mainHeight"/>
                        <form:input path="cameraX" type="number" id="cameraX"/>
                        <form:input path="cameraY" type="number" id="cameraY"/>
                        <form:input path="cameraWidth" type="number" id="cameraWidth"/>
                        <form:input path="cameraHeight" type="number" id="cameraHeight"/>
                    </div>
                    <div class="mt-3">
                        <label class="form-label" for="saveScope">Salvar layout</label>
                        <form:select path="saveScope" cssClass="form-select" id="saveScope">
                            <form:option value="PROJECT" label="Apenas neste projeto"/>
                            <form:option value="GLOBAL" label="Neste projeto e como meu padrao"/>
                        </form:select>
                    </div>
                </div>
            </div>
            <form:errors path="*" cssClass="text-danger small"/>
            <div>
                <button class="btn btn-outline-info btn-sm" type="submit">Salvar layout vertical</button>
                <button class="btn btn-outline-warning btn-sm" type="button" id="saveClipLayoutButton" disabled>
                    Salvar neste clip
                </button>
                <button class="btn btn-warning btn-sm" type="button" id="regenerateClipVerticalButton" disabled>
                    Salvar e regerar vertical deste clip
                </button>
            </div>
        </form:form>
    </section>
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
            <div class="d-flex align-items-center justify-content-between mb-3">
                <h2 class="h5 m-0" id="clipFormTitle">Novo trecho</h2>
                <button class="btn btn-outline-light btn-sm d-none" id="cancelClipEdit" type="button">Cancelar edicao</button>
            </div>
            <form:form action="/projects/${project.id}/clips" method="post" modelAttribute="clipForm" cssClass="d-grid gap-3">
                <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                <form:hidden path="id" id="clipId"/>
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
                <div class="border rounded p-3">
                    <div class="form-check mb-3">
                        <form:checkbox path="collectionItem" cssClass="form-check-input" id="collectionItem"/>
                        <label class="form-check-label" for="collectionItem">Adicionar em colecao</label>
                    </div>
                    <label class="form-label" for="collectionId">Colecao existente</label>
                    <form:select path="collectionId" cssClass="form-select" id="collectionId">
                        <form:option value="" label="Criar nova ou manter sem colecao"/>
                        <c:forEach items="${collections}" var="collection">
                            <form:option value="${collection.id}" label="${collection.name}"/>
                        </c:forEach>
                    </form:select>
                    <label class="form-label mt-3" for="newCollectionName">Nova colecao</label>
                    <form:input path="newCollectionName" cssClass="form-control" id="newCollectionName" maxlength="120"/>
                    <form:errors path="newCollectionName" cssClass="text-danger small"/>
                </div>
                <div class="border rounded p-3">
                    <h3 class="h6 mb-3">Metadados</h3>
                    <div class="row g-2">
                        <div class="col-md-6">
                            <label class="form-label" for="category">Categoria</label>
                            <form:input path="category" cssClass="form-control" id="category" maxlength="40"/>
                        </div>
                        <div class="col-md-6">
                            <label class="form-label" for="videoFormat">Formato</label>
                            <form:select path="videoFormat" cssClass="form-select" id="videoFormat">
                                <form:option value="" label=""/>
                                <form:option value="horizontal" label="horizontal"/>
                                <form:option value="vertical" label="vertical"/>
                                <form:option value="ambos" label="ambos"/>
                            </form:select>
                        </div>
                        <div class="col-md-8">
                            <label class="form-label" for="thumbnailText">Texto thumbnail</label>
                            <form:input path="thumbnailText" cssClass="form-control" id="thumbnailText" maxlength="120"/>
                        </div>
                        <div class="col-md-4">
                            <label class="form-label" for="viralScore">Nota viral</label>
                            <form:input path="viralScore" type="number" min="0" max="10" cssClass="form-control" id="viralScore"/>
                        </div>
                    </div>
                    <div class="mt-2">
                        <label class="form-label" for="objectiveVideo">Objetivo</label>
                        <form:textarea path="objectiveVideo" cssClass="form-control" id="objectiveVideo" rows="2" maxlength="4000"/>
                    </div>
                    <div class="mt-2">
                        <label class="form-label" for="initialHook">Gancho inicial</label>
                        <form:textarea path="initialHook" cssClass="form-control" id="initialHook" rows="2" maxlength="4000"/>
                    </div>
                    <div class="mt-2">
                        <label class="form-label" for="suggestedCaption">Legenda sugerida</label>
                        <form:textarea path="suggestedCaption" cssClass="form-control" id="suggestedCaption" rows="2" maxlength="4000"/>
                    </div>
                    <div class="mt-2">
                        <label class="form-label" for="suggestedTags">Tags sugeridas</label>
                        <form:textarea path="suggestedTags" cssClass="form-control" id="suggestedTags" rows="2" maxlength="4000"/>
                    </div>
                    <div class="row g-2 mt-1">
                        <div class="col-md-4">
                            <label class="form-label" for="mainEmotion">Emocao</label>
                            <form:input path="mainEmotion" cssClass="form-control" id="mainEmotion" maxlength="120"/>
                        </div>
                        <div class="col-md-2">
                            <label class="form-label" for="retentionPotential">Ret.</label>
                            <form:input path="retentionPotential" type="number" min="0" max="10" cssClass="form-control" id="retentionPotential"/>
                        </div>
                        <div class="col-md-2">
                            <label class="form-label" for="commentsPotential">Com.</label>
                            <form:input path="commentsPotential" type="number" min="0" max="10" cssClass="form-control" id="commentsPotential"/>
                        </div>
                        <div class="col-md-2">
                            <label class="form-label" for="sharesPotential">Share</label>
                            <form:input path="sharesPotential" type="number" min="0" max="10" cssClass="form-control" id="sharesPotential"/>
                        </div>
                        <div class="col-md-2">
                            <label class="form-label" for="subscribersPotential">Inscr.</label>
                            <form:input path="subscribersPotential" type="number" min="0" max="10" cssClass="form-control" id="subscribersPotential"/>
                        </div>
                    </div>
                </div>
                <form:errors path="*" cssClass="text-danger small"/>
                <button class="btn btn-primary" id="clipSubmitButton" type="submit">Adicionar trecho</button>
            </form:form>
        </section>
    </div>

    <section class="mt-4">
        <div class="d-flex align-items-center justify-content-between mb-3">
            <h2 class="h5 m-0">Trechos marcados</h2>
            <div class="d-flex align-items-center gap-2">
                <span class="badge text-bg-secondary">${clips.size()}</span>
                <form action="/projects/${project.id}/generate" method="post" class="m-0">
                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                    <c:choose>
                        <c:when test="${!hasGenerationItems}">
                            <button class="btn btn-success btn-sm" type="submit" disabled>Gerar clips</button>
                        </c:when>
                        <c:otherwise>
                            <button class="btn btn-success btn-sm" type="submit">Gerar clips</button>
                        </c:otherwise>
                    </c:choose>
                </form>
            </div>
        </div>
        <div class="border rounded p-3 mb-3 d-none" id="generationProgress"
             data-status-url="/projects/${project.id}/generation-status">
            <div class="d-flex align-items-center justify-content-between gap-3 mb-2">
                <div>
                    <div class="fw-semibold" id="generationStatusLabel">Geracao</div>
                    <div class="small text-secondary" id="generationMessage">Aguardando atualizacao...</div>
                </div>
                <span class="badge text-bg-info" id="generationBadge">-</span>
            </div>
            <div class="progress mb-2" role="progressbar" aria-label="Progresso da geracao">
                <div class="progress-bar" id="generationProgressBar" style="width: 0%">0%</div>
            </div>
            <div class="small text-secondary" id="generationCurrentClip"></div>
            <div class="small text-danger mt-2 d-none" id="generationError"></div>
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
                            <th>Metadados</th>
                            <th>Inicio</th>
                            <th>Fim</th>
                            <th>Status</th>
                            <th>Arquivo</th>
                            <th>Acoes</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach items="${clips}" var="clip">
                            <c:set var="clipPreviewUrl" value=""/>
                            <c:if test="${clip.status == 'READY'}">
                                <c:set var="clipPreviewUrl" value="/projects/${project.id}/clips/${clip.id}/watch"/>
                            </c:if>
                            <tr class="clip-row"
                                id="clip-row-${clip.id}"
                                role="button"
                                tabindex="0"
                                data-clip-id="${clip.id}"
                                data-title="<c:out value='${clip.title}'/>"
                                data-description="<c:out value='${clip.description}'/>"
                                data-editing-tips="<c:out value='${clip.editingTips}'/>"
                                data-start-seconds="${clip.startSeconds}"
                                data-end-seconds="${clip.endSeconds}"
                                data-collection-item="${clip.collectionItem}"
                                data-collection-id="${clip.collection != null ? clip.collection.id : ''}"
                                data-category="<c:out value='${clip.category}'/>"
                                data-thumbnail-text="<c:out value='${clip.thumbnailText}'/>"
                                data-video-format="<c:out value='${clip.videoFormat}'/>"
                                data-objective-video="<c:out value='${clip.objectiveVideo}'/>"
                                data-initial-hook="<c:out value='${clip.initialHook}'/>"
                                data-suggested-caption="<c:out value='${clip.suggestedCaption}'/>"
                                data-suggested-tags="<c:out value='${clip.suggestedTags}'/>"
                                data-viral-score="<c:out value='${clip.viralScore}'/>"
                                data-main-emotion="<c:out value='${clip.mainEmotion}'/>"
                                data-retention-potential="<c:out value='${clip.retentionPotential}'/>"
                                data-comments-potential="<c:out value='${clip.commentsPotential}'/>"
                                data-shares-potential="<c:out value='${clip.sharesPotential}'/>"
                                data-subscribers-potential="<c:out value='${clip.subscribersPotential}'/>"
                                data-preview-url="${clipPreviewUrl}"
                                data-clip-ready="${clip.status == 'READY'}"
                                data-vertical-enabled="<c:out value='${clip.verticalEnabled}'/>"
                                data-vertical-layers-json="<c:out value='${clip.verticalLayersJson}'/>">
                                <td><c:out value="${clip.title}"/></td>
                                <td class="small text-secondary"><c:out value="${clip.description}"/></td>
                                <td class="small text-secondary"><c:out value="${clip.editingTips}"/></td>
                                <td class="small">
                                    <div><span class="badge text-bg-secondary"><c:out value="${clip.category}"/></span></div>
                                    <c:if test="${not empty clip.thumbnailText}">
                                        <div class="text-info"><c:out value="${clip.thumbnailText}"/></div>
                                    </c:if>
                                    <c:if test="${clip.viralScore != null}">
                                        <div class="text-secondary">Viral: <c:out value="${clip.viralScore}"/></div>
                                    </c:if>
                                </td>
                                <td><c:out value="${clip.startSeconds}"/>s</td>
                                <td><c:out value="${clip.endSeconds}"/>s</td>
                                <td><span class="badge text-bg-secondary"><c:out value="${clip.status}"/></span></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${clip.status == 'READY'}">
                                            <div class="d-grid gap-2" data-ignore-clip-select>
                                                <video class="w-100 rounded bg-black"
                                                       controls
                                                       preload="metadata"
                                                       src="/projects/${project.id}/clips/${clip.id}/watch"></video>
                                                <c:if test="${clip.verticalOutputPath != null}">
                                                    <video class="w-100 rounded bg-black"
                                                           controls
                                                           preload="metadata"
                                                           src="/projects/${project.id}/clips/${clip.id}/vertical/watch"></video>
                                                </c:if>
                                                <div class="d-flex flex-wrap gap-2">
                                                    <a class="btn btn-outline-info btn-sm"
                                                       href="/projects/${project.id}/clips/${clip.id}/download">Baixar horizontal</a>
                                                    <c:if test="${clip.verticalOutputPath != null}">
                                                        <a class="btn btn-outline-info btn-sm"
                                                           href="/projects/${project.id}/clips/${clip.id}/vertical/download">Baixar vertical</a>
                                                    </c:if>
                                                    <form action="/projects/${project.id}/clips/${clip.id}/vertical/regenerate-saved"
                                                          method="post"
                                                          class="m-0">
                                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                        <button class="btn btn-warning btn-sm" type="submit">Regerar vertical</button>
                                                    </form>
                                                    <c:if test="${instagramConfigured}">
                                                        <form action="/projects/${project.id}/clips/${clip.id}/post/INSTAGRAM" method="post" class="m-0">
                                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                            <button class="btn btn-outline-light btn-sm" type="submit">Instagram</button>
                                                        </form>
                                                    </c:if>
                                                    <c:if test="${youtubeConfigured}">
                                                        <form action="/projects/${project.id}/clips/${clip.id}/post/YOUTUBE" method="post" class="m-0">
                                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                            <button class="btn btn-outline-light btn-sm" type="submit">YouTube</button>
                                                        </form>
                                                    </c:if>
                                                    <c:if test="${tiktokConfigured}">
                                                        <form action="/projects/${project.id}/clips/${clip.id}/post/TIKTOK" method="post" class="m-0">
                                                            <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                            <button class="btn btn-outline-light btn-sm" type="submit">TikTok</button>
                                                        </form>
                                                    </c:if>
                                                    <form action="/projects/${project.id}/clips/${clip.id}/keep" method="post" class="m-0">
                                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                        <button class="btn btn-outline-success btn-sm" type="submit">Manter</button>
                                                    </form>
                                                    <form action="/projects/${project.id}/clips/${clip.id}/delete-file" method="post" class="m-0">
                                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                        <button class="btn btn-outline-danger btn-sm" type="submit">Apagar</button>
                                                    </form>
                                                </div>
                                                <c:if test="${clip.generatedFileKeep}">
                                                    <span class="small text-success">Marcado para manter</span>
                                                </c:if>
                                            </div>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="text-secondary small">-</span>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <form action="/projects/${project.id}/clips/${clip.id}/generate"
                                          method="post"
                                          class="m-0 mb-2"
                                          data-ignore-clip-select>
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                        <button class="btn btn-outline-success btn-sm" type="submit">Baixar e gerar</button>
                                    </form>
                                    <form action="/projects/${project.id}/clips/${clip.id}/delete"
                                          method="post"
                                          class="m-0"
                                          data-ignore-clip-select>
                                        <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                        <button class="btn btn-outline-danger btn-sm" type="submit">Excluir</button>
                                    </form>
                                </td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
        <c:if test="${not empty collections}">
            <div class="mt-4">
                <h3 class="h5 mb-3">Colecoes</h3>
                <div class="d-grid gap-3">
                    <c:forEach items="${collections}" var="collection">
                        <div class="border rounded p-3">
                            <div class="d-flex align-items-start justify-content-between gap-3 mb-3">
                                <div>
                                    <h4 class="h6 mb-1"><c:out value="${collection.name}"/></h4>
                                    <div class="small text-secondary">${fn:length(collectionItems[collection.id])} trecho(s)</div>
                                    <c:if test="${not empty collection.theme}">
                                        <div class="small text-info"><c:out value="${collection.theme}"/></div>
                                    </c:if>
                                    <c:if test="${collection.viralScore != null}">
                                        <div class="small text-secondary">Viral: <c:out value="${collection.viralScore}"/></div>
                                    </c:if>
                                </div>
                                <c:if test="${collection.outputPath != null}">
                                    <div class="d-flex flex-wrap gap-2" data-ignore-clip-select>
                                        <a class="btn btn-outline-info btn-sm"
                                           href="/projects/${project.id}/collections/${collection.id}/download">Baixar colecao</a>
                                    </div>
                                </c:if>
                            </div>
                            <c:if test="${collection.outputPath != null}">
                                <video class="w-100 rounded bg-black mb-3"
                                       controls
                                       preload="metadata"
                                       src="/projects/${project.id}/collections/${collection.id}/watch"></video>
                            </c:if>
                            <div class="table-responsive">
                                <table class="table table-dark table-sm align-middle mb-0">
                                    <thead>
                                    <tr>
                                        <th>Ordem</th>
                                        <th>Nome</th>
                                        <th>Inicio</th>
                                        <th>Fim</th>
                                        <th>Status</th>
                                        <th>Acoes</th>
                                    </tr>
                                    </thead>
                                    <tbody>
                                    <c:forEach items="${collectionItems[collection.id]}" var="clip">
                                        <c:set var="clipPreviewUrl" value=""/>
                                        <c:if test="${clip.status == 'READY'}">
                                            <c:set var="clipPreviewUrl" value="/projects/${project.id}/clips/${clip.id}/watch"/>
                                        </c:if>
                                        <tr class="clip-row"
                                            id="clip-row-${clip.id}"
                                            role="button"
                                            tabindex="0"
                                            data-clip-id="${clip.id}"
                                            data-title="<c:out value='${clip.title}'/>"
                                            data-description="<c:out value='${clip.description}'/>"
                                            data-editing-tips="<c:out value='${clip.editingTips}'/>"
                                            data-start-seconds="${clip.startSeconds}"
                                            data-end-seconds="${clip.endSeconds}"
                                            data-collection-item="true"
                                            data-collection-id="${collection.id}"
                                            data-category="<c:out value='${clip.category}'/>"
                                            data-thumbnail-text="<c:out value='${clip.thumbnailText}'/>"
                                            data-video-format="<c:out value='${clip.videoFormat}'/>"
                                            data-objective-video="<c:out value='${clip.objectiveVideo}'/>"
                                            data-initial-hook="<c:out value='${clip.initialHook}'/>"
                                            data-suggested-caption="<c:out value='${clip.suggestedCaption}'/>"
                                            data-suggested-tags="<c:out value='${clip.suggestedTags}'/>"
                                            data-viral-score="<c:out value='${clip.viralScore}'/>"
                                            data-main-emotion="<c:out value='${clip.mainEmotion}'/>"
                                            data-retention-potential="<c:out value='${clip.retentionPotential}'/>"
                                            data-comments-potential="<c:out value='${clip.commentsPotential}'/>"
                                            data-shares-potential="<c:out value='${clip.sharesPotential}'/>"
                                            data-subscribers-potential="<c:out value='${clip.subscribersPotential}'/>"
                                            data-preview-url="${clipPreviewUrl}"
                                            data-clip-ready="${clip.status == 'READY'}"
                                            data-vertical-enabled="<c:out value='${clip.verticalEnabled}'/>"
                                            data-vertical-layers-json="<c:out value='${clip.verticalLayersJson}'/>">
                                            <td><c:out value="${clip.collectionOrder}"/></td>
                                            <td><c:out value="${clip.title}"/></td>
                                            <td><c:out value="${clip.startSeconds}"/>s</td>
                                            <td><c:out value="${clip.endSeconds}"/>s</td>
                                            <td><span class="badge text-bg-secondary"><c:out value="${clip.status}"/></span></td>
                                            <td>
                                                <form action="/projects/${project.id}/clips/${clip.id}/delete"
                                                      method="post"
                                                      class="m-0"
                                                      data-ignore-clip-select>
                                                    <input type="hidden" name="${_csrf.parameterName}" value="${_csrf.token}"/>
                                                    <button class="btn btn-outline-danger btn-sm" type="submit">Excluir</button>
                                                </form>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </c:forEach>
                </div>
            </div>
        </c:if>
    </section>
</main>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
    let player;
    const clipFormTitle = document.getElementById('clipFormTitle');
    const clipSubmitButton = document.getElementById('clipSubmitButton');
    const cancelClipEdit = document.getElementById('cancelClipEdit');
    const clipId = document.getElementById('clipId');
    const clipTitle = document.getElementById('clipTitle');
    const description = document.getElementById('description');
    const editingTips = document.getElementById('editingTips');
    const startSeconds = document.getElementById('startSeconds');
    const endSeconds = document.getElementById('endSeconds');
    const collectionItem = document.getElementById('collectionItem');
    const collectionId = document.getElementById('collectionId');
    const newCollectionName = document.getElementById('newCollectionName');
    const metadataFields = {
        category: document.getElementById('category'),
        thumbnailText: document.getElementById('thumbnailText'),
        videoFormat: document.getElementById('videoFormat'),
        objectiveVideo: document.getElementById('objectiveVideo'),
        initialHook: document.getElementById('initialHook'),
        suggestedCaption: document.getElementById('suggestedCaption'),
        suggestedTags: document.getElementById('suggestedTags'),
        viralScore: document.getElementById('viralScore'),
        mainEmotion: document.getElementById('mainEmotion'),
        retentionPotential: document.getElementById('retentionPotential'),
        commentsPotential: document.getElementById('commentsPotential'),
        sharesPotential: document.getElementById('sharesPotential'),
        subscribersPotential: document.getElementById('subscribersPotential')
    };
    const geminiPrompt = document.getElementById('geminiPrompt');
    const copyGeminiPrompt = document.getElementById('copyGeminiPrompt');
    const generationProgress = document.getElementById('generationProgress');
    const generationStatusLabel = document.getElementById('generationStatusLabel');
    const generationMessage = document.getElementById('generationMessage');
    const generationBadge = document.getElementById('generationBadge');
    const generationProgressBar = document.getElementById('generationProgressBar');
    const generationCurrentClip = document.getElementById('generationCurrentClip');
    const generationError = document.getElementById('generationError');
    const verticalEnabled = document.getElementById('verticalEnabled');
    const layersJson = document.getElementById('layersJson');
    const sourceFrame = document.getElementById('sourceFrame');
    const sourceInteractionSurface = document.getElementById('sourceInteractionSurface');
    const sourceSelection = document.getElementById('sourceSelection');
    const copyPreviewFrameButton = document.getElementById('copyPreviewFrameButton');
    const previewFrameStatus = document.getElementById('previewFrameStatus');
    const targetFrame = document.getElementById('targetFrame');
    const layerList = document.getElementById('layerList');
    const addLayerButton = document.getElementById('addLayerButton');
    const saveClipLayoutButton = document.getElementById('saveClipLayoutButton');
    const regenerateClipVerticalButton = document.getElementById('regenerateClipVerticalButton');
    const activeSourceLayerName = document.getElementById('activeSourceLayerName');
    const activeTargetLayerName = document.getElementById('activeTargetLayerName');
    const layerInputs = {
        sourceX: document.getElementById('sourceX'),
        sourceY: document.getElementById('sourceY'),
        sourceWidth: document.getElementById('sourceWidth'),
        sourceHeight: document.getElementById('sourceHeight'),
        targetX: document.getElementById('targetX'),
        targetY: document.getElementById('targetY'),
        targetWidth: document.getElementById('targetWidth'),
        targetHeight: document.getElementById('targetHeight')
    };
    const legacyFields = {
        mainX: document.getElementById('mainX'),
        mainY: document.getElementById('mainY'),
        mainWidth: document.getElementById('mainWidth'),
        mainHeight: document.getElementById('mainHeight'),
        cameraX: document.getElementById('cameraX'),
        cameraY: document.getElementById('cameraY'),
        cameraWidth: document.getElementById('cameraWidth'),
        cameraHeight: document.getElementById('cameraHeight')
    };
    const defaultPreviewUrl = '${sourcePreviewUrl}';
    const projectVerticalAction = layersJson.form.getAttribute('action');
    const projectLayersJson = layersJson.value || '';
    const projectVerticalEnabled = verticalEnabled.checked;
    const generationReloadKey = 'clipper-generation-reloaded-${project.id}';
    let activeLayerIndex = 0;
    let verticalLayers = loadInitialLayers();
    let sourceDragStart = null;
    let currentPreviewUrl = defaultPreviewUrl;
    let currentPreviewClipStart = 0;
    let selectedClipReady = false;

    function formatVideoTime(seconds) {
        const totalSeconds = Math.max(0, Math.floor(Number(seconds) || 0));
        const minutes = Math.floor(totalSeconds / 60);
        return minutes + ':' + String(totalSeconds % 60).padStart(2, '0');
    }

    function copyCurrentPreviewFrameToEditor() {
        if (!player || typeof player.getCurrentTime !== 'function') {
            return;
        }
        const seconds = Number(player.getCurrentTime() || 0);
        const video = sourcePreviewVideo();
        if (video) {
            nudgePreviewFrame(video);
        }
        if (previewFrameStatus) {
            previewFrameStatus.textContent = 'Referência atualizada em ' + formatVideoTime(seconds) + '.';
        }
        refreshTargetCanvases();
    }

    if (copyPreviewFrameButton) {
        copyPreviewFrameButton.addEventListener('click', copyCurrentPreviewFrameToEditor);
    }
    function onYouTubeIframeAPIReady() {
        player = new YT.Player('youtube-player');
        startYoutubePreviewSync();
    }

    document.querySelectorAll('[data-fill-current-time]').forEach((button) => {
        button.addEventListener('click', () => {
            if (!player || typeof player.getCurrentTime !== 'function') {
                return;
            }
            const field = document.getElementById(button.dataset.fillCurrentTime);
            field.value = Math.floor(player.getCurrentTime() || 0);
            copyCurrentPreviewFrameToEditor();
        });
    });

    function sanitizeTimeField(field) {
        field.value = field.value.replace(/\D/g, '');
    }

    [startSeconds, endSeconds].forEach((field) => {
        field.addEventListener('paste', () => {
            setTimeout(() => sanitizeTimeField(field), 0);
        });
        field.addEventListener('input', () => sanitizeTimeField(field));
    });

    if (copyGeminiPrompt && geminiPrompt) {
        copyGeminiPrompt.addEventListener('click', () => {
            geminiPrompt.select();
            if (navigator.clipboard) {
                navigator.clipboard.writeText(geminiPrompt.value);
            } else {
                document.execCommand('copy');
            }
            copyGeminiPrompt.textContent = 'Copiado';
            setTimeout(() => copyGeminiPrompt.textContent = 'Copiar prompt', 1500);
        });
    }

    function clampPercent(value, min) {
        const parsed = Number.parseInt(value || '0', 10);
        if (Number.isNaN(parsed)) {
            return min;
        }
        return Math.min(100, Math.max(min, parsed));
    }

    function defaultLayers() {
        return [
            {
                name: 'Principal',
                sourceX: 0, sourceY: 0, sourceWidth: 100, sourceHeight: 100,
                targetX: clampPercent(legacyFields.mainX.value, 0),
                targetY: clampPercent(legacyFields.mainY.value, 0),
                targetWidth: clampPercent(legacyFields.mainWidth.value, 1),
                targetHeight: clampPercent(legacyFields.mainHeight.value, 1),
                zIndex: 0
            },
            {
                name: 'Camera',
                sourceX: clampPercent(legacyFields.cameraX.value, 0),
                sourceY: clampPercent(legacyFields.cameraY.value, 0),
                sourceWidth: clampPercent(legacyFields.cameraWidth.value, 1),
                sourceHeight: clampPercent(legacyFields.cameraHeight.value, 1),
                targetX: clampPercent(legacyFields.cameraX.value, 0),
                targetY: clampPercent(legacyFields.cameraY.value, 0),
                targetWidth: clampPercent(legacyFields.cameraWidth.value, 1),
                targetHeight: clampPercent(legacyFields.cameraHeight.value, 1),
                zIndex: 1
            }
        ];
    }

    function normalizeLayer(layer, index) {
        const normalized = {
            name: (layer.name || ('Layer ' + (index + 1))).toString().slice(0, 40),
            sourceX: clampPercent(layer.sourceX, 0),
            sourceY: clampPercent(layer.sourceY, 0),
            sourceWidth: clampPercent(layer.sourceWidth, 1),
            sourceHeight: clampPercent(layer.sourceHeight, 1),
            targetX: clampPercent(layer.targetX, 0),
            targetY: clampPercent(layer.targetY, 0),
            targetWidth: clampPercent(layer.targetWidth, 1),
            targetHeight: clampPercent(layer.targetHeight, 1),
            zIndex: index
        };
        fitRect(normalized, 'source');
        fitRect(normalized, 'target');
        return normalized;
    }

    function loadInitialLayers() {
        if (layersJson && layersJson.value) {
            try {
                const parsed = JSON.parse(layersJson.value);
                if (Array.isArray(parsed) && parsed.length > 0) {
                    return parsed.map(normalizeLayer);
                }
            } catch (error) {
                console.warn('Invalid vertical layers json', error);
            }
        }
        return defaultLayers().map(normalizeLayer);
    }

    function loadLayersFromJson(json) {
        layersJson.value = json || '';
        activeLayerIndex = 0;
        verticalLayers = loadInitialLayers();
        renderLayerEditor();
    }

    function fitRect(layer, prefix) {
        const xKey = prefix + 'X';
        const yKey = prefix + 'Y';
        const widthKey = prefix + 'Width';
        const heightKey = prefix + 'Height';
        layer[widthKey] = Math.max(1, Math.min(layer[widthKey], 100 - layer[xKey]));
        layer[heightKey] = Math.max(1, Math.min(layer[heightKey], 100 - layer[yKey]));
    }

    function syncLayerFromInputs() {
        const layer = verticalLayers[activeLayerIndex];
        if (!layer) {
            return;
        }
        Object.entries(layerInputs).forEach(([key, input]) => {
            layer[key] = clampPercent(input.value, key.endsWith('Width') || key.endsWith('Height') ? 1 : 0);
        });
        fitRect(layer, 'source');
        fitRect(layer, 'target');
        updateLayerInputs();
        renderLayerEditor();
    }

    function updateLayerInputs() {
        const layer = verticalLayers[activeLayerIndex];
        if (!layer) {
            return;
        }
        Object.entries(layerInputs).forEach(([key, input]) => {
            input.value = layer[key];
        });
        activeSourceLayerName.textContent = layer.name;
        activeTargetLayerName.textContent = layer.name;
    }

    function renderSourceSelection() {
        const layer = verticalLayers[activeLayerIndex];
        if (!layer || !sourceSelection) {
            return;
        }
        sourceSelection.style.left = layer.sourceX + '%';
        sourceSelection.style.top = layer.sourceY + '%';
        sourceSelection.style.width = layer.sourceWidth + '%';
        sourceSelection.style.height = layer.sourceHeight + '%';
    }

    function renderTargetFrame() {
        if (!targetFrame) {
            return;
        }
        targetFrame.innerHTML = '';
        verticalLayers.forEach((layer, index) => {
            const element = document.createElement('div');
            element.className = 'position-absolute border rounded overflow-hidden ' + (index === activeLayerIndex ? 'border-info' : 'border-secondary');
            element.style.left = layer.targetX + '%';
            element.style.top = layer.targetY + '%';
            element.style.width = layer.targetWidth + '%';
            element.style.height = layer.targetHeight + '%';
            element.style.zIndex = String(index + 1);

            const canvas = document.createElement('canvas');
            canvas.className = 'w-100 h-100';
            canvas.dataset.layerCanvas = String(index);
            canvas.width = Math.max(2, Math.round(layer.targetWidth * 6));
            canvas.height = Math.max(2, Math.round(layer.targetHeight * 10));
            element.appendChild(canvas);

            const label = document.createElement('span');
            label.className = 'position-absolute top-0 start-0 badge text-bg-dark rounded-0';
            label.textContent = layer.name;
            element.appendChild(label);
            element.addEventListener('click', () => {
                selectLayer(index, true);
            });
            targetFrame.appendChild(element);
        });
        refreshTargetCanvases();
    }

    function sourcePreviewVideo() {
        return sourceFrame ? sourceFrame.querySelector('video') : null;
    }

    function initSourcePreviewEvents() {
        const video = sourcePreviewVideo();
        if (!video || video.dataset.previewEventsBound === 'true') {
            return;
        }
        video.dataset.previewEventsBound = 'true';
        ['loadedmetadata', 'loadeddata', 'seeked', 'canplay'].forEach((eventName) => {
            video.addEventListener(eventName, refreshTargetCanvases);
        });
        syncPreviewToPlayerTime();
    }

    function refreshTargetCanvases() {
        const video = sourcePreviewVideo();
        if (!video || !video.videoWidth || !video.videoHeight) {
            return;
        }
        targetFrame.querySelectorAll('canvas[data-layer-canvas]').forEach((canvas) => {
            const layer = verticalLayers[Number(canvas.dataset.layerCanvas)];
            if (layer) {
                drawLayerCanvas(canvas, layer, video);
            }
        });
    }

    function drawLayerCanvas(canvas, layer, video) {
        const context = canvas.getContext('2d');
        if (!context) {
            return;
        }
        const sourceX = video.videoWidth * layer.sourceX / 100;
        const sourceY = video.videoHeight * layer.sourceY / 100;
        let sourceWidth = video.videoWidth * layer.sourceWidth / 100;
        let sourceHeight = video.videoHeight * layer.sourceHeight / 100;
        const targetAspect = canvas.width / canvas.height;
        const sourceAspect = sourceWidth / sourceHeight;
        let drawX = sourceX;
        let drawY = sourceY;

        if (sourceAspect > targetAspect) {
            const fittedWidth = sourceHeight * targetAspect;
            drawX += (sourceWidth - fittedWidth) / 2;
            sourceWidth = fittedWidth;
        } else if (sourceAspect < targetAspect) {
            const fittedHeight = sourceWidth / targetAspect;
            drawY += (sourceHeight - fittedHeight) / 2;
            sourceHeight = fittedHeight;
        }

        context.clearRect(0, 0, canvas.width, canvas.height);
        try {
            context.drawImage(video, drawX, drawY, sourceWidth, sourceHeight, 0, 0, canvas.width, canvas.height);
        } catch (error) {
            context.fillStyle = '#000';
            context.fillRect(0, 0, canvas.width, canvas.height);
        }
    }

    function nudgePreviewFrame(video) {
        const seek = () => {
            try {
                const targetTime = previewTimeFromPlayer();
                video.currentTime = Math.min(targetTime, Math.max(0, video.duration || targetTime));
            } catch (error) {
                // Some browsers reject seeking before enough data is buffered.
            }
        };
        if (video.readyState >= 1) {
            seek();
        } else {
            video.addEventListener('loadedmetadata', seek, {once: true});
        }
    }

    function previewTimeFromPlayer() {
        if (!player || typeof player.getCurrentTime !== 'function') {
            return 0.25;
        }
        return Math.max(0, Number(player.getCurrentTime() || 0) - currentPreviewClipStart);
    }

    function syncPreviewToPlayerTime() {
        const video = sourcePreviewVideo();
        if (!video || !player || typeof player.getCurrentTime !== 'function') {
            return;
        }
        const targetTime = previewTimeFromPlayer();
        const duration = Number.isFinite(video.duration) && video.duration > 0 ? video.duration : targetTime;
        const clampedTime = Math.min(targetTime, duration);
        if (Math.abs((video.currentTime || 0) - clampedTime) < 0.25) {
            refreshTargetCanvases();
            return;
        }
        try {
            video.currentTime = clampedTime;
        } catch (error) {
            // Some browsers reject seeking before metadata is ready.
        }
    }

    function startYoutubePreviewSync() {
        setInterval(() => {
            syncPreviewToPlayerTime();
        }, 500);
    }

    function renderLayerList() {
        layerList.innerHTML = '';
        verticalLayers.forEach((layer, index) => {
            const item = document.createElement('div');
            item.className = 'list-group-item list-group-item-action bg-dark text-light border-secondary ' + (index === activeLayerIndex ? 'active' : '');
            item.innerHTML = '<div class="d-flex align-items-center gap-2">'
                + '<button class="btn btn-outline-light btn-sm" type="button" data-layer-up="' + index + '">Up</button>'
                + '<button class="btn btn-outline-light btn-sm" type="button" data-layer-down="' + index + '">Down</button>'
                + '<input class="form-control form-control-sm" value="' + escapeHtml(layer.name) + '" data-layer-name="' + index + '">'
                + '<button class="btn btn-outline-danger btn-sm" type="button" data-layer-remove="' + index + '">X</button>'
                + '</div>';
            item.addEventListener('click', (event) => {
                if (event.target.matches('button')) {
                    return;
                }
                selectLayer(index, true);
            });
            layerList.appendChild(item);
        });
    }

    function updateLayerListActiveState() {
        layerList.querySelectorAll('.list-group-item').forEach((item, index) => {
            item.classList.toggle('active', index === activeLayerIndex);
        });
    }

    function selectLayer(index, rerenderList) {
        activeLayerIndex = index;
        serializeLayers();
        updateLayerInputs();
        renderSourceSelection();
        renderTargetFrame();
        if (rerenderList) {
            renderLayerList();
        } else {
            updateLayerListActiveState();
        }
    }

    function escapeHtml(value) {
        return value.replace(/[&<>"']/g, (char) => ({
            '&': '&amp;',
            '<': '&lt;',
            '>': '&gt;',
            '"': '&quot;',
            "'": '&#39;'
        })[char]);
    }

    function serializeLayers() {
        verticalLayers = verticalLayers.map(normalizeLayer);
        layersJson.value = JSON.stringify(verticalLayers);
        const main = verticalLayers[0] || defaultLayers()[0];
        const camera = verticalLayers[1] || defaultLayers()[1];
        legacyFields.mainX.value = main.targetX;
        legacyFields.mainY.value = main.targetY;
        legacyFields.mainWidth.value = main.targetWidth;
        legacyFields.mainHeight.value = main.targetHeight;
        legacyFields.cameraX.value = camera.targetX;
        legacyFields.cameraY.value = camera.targetY;
        legacyFields.cameraWidth.value = camera.targetWidth;
        legacyFields.cameraHeight.value = camera.targetHeight;
    }

    function renderLayerEditor() {
        serializeLayers();
        updateLayerInputs();
        renderSourceSelection();
        renderTargetFrame();
        initSourcePreviewEvents();
        renderLayerList();
    }

    function setVerticalPreset(values) {
        if (verticalLayers.length < 2) {
            verticalLayers.push(normalizeLayer({
                name: 'Camera',
                sourceX: 64, sourceY: 68, sourceWidth: 32, sourceHeight: 18,
                targetX: 64, targetY: 68, targetWidth: 32, targetHeight: 18
            }, 1));
        }
        Object.assign(verticalLayers[0], {
            targetX: values.mainX, targetY: values.mainY, targetWidth: values.mainWidth, targetHeight: values.mainHeight
        });
        Object.assign(verticalLayers[1], {
            targetX: values.cameraX, targetY: values.cameraY, targetWidth: values.cameraWidth, targetHeight: values.cameraHeight
        });
        verticalLayers = verticalLayers.map(normalizeLayer);
        renderLayerEditor();
    }

    Object.values(layerInputs).forEach((field) => {
        field.addEventListener('input', syncLayerFromInputs);
    });

    document.querySelectorAll('[data-vertical-preset]').forEach((button) => {
        button.addEventListener('click', () => {
            if (button.dataset.verticalPreset === 'split') {
                setVerticalPreset({
                    mainX: 0, mainY: 0, mainWidth: 100, mainHeight: 62,
                    cameraX: 0, cameraY: 62, cameraWidth: 100, cameraHeight: 38
                });
            } else if (button.dataset.verticalPreset === 'camera-bottom') {
                setVerticalPreset({
                    mainX: 0, mainY: 0, mainWidth: 100, mainHeight: 100,
                    cameraX: 58, cameraY: 72, cameraWidth: 38, cameraHeight: 21
                });
            } else {
                setVerticalPreset({
                    mainX: 0, mainY: 0, mainWidth: 100, mainHeight: 100,
                    cameraX: 64, cameraY: 68, cameraWidth: 32, cameraHeight: 18
                });
            }
        });
    });

    function setVerticalPreviewVideo(url, clipStart) {
        const previewUrl = url || defaultPreviewUrl;
        if (!previewUrl) {
            currentPreviewUrl = '';
            currentPreviewClipStart = 0;
            refreshTargetCanvases();
            return;
        }
        currentPreviewUrl = previewUrl;
        currentPreviewClipStart = Number(clipStart || 0);
        sourceFrame.querySelectorAll('video').forEach((video) => {
            if (video.getAttribute('src') === previewUrl) {
                syncPreviewToPlayerTime();
                refreshTargetCanvases();
                return;
            }
            video.setAttribute('src', previewUrl);
            video.preload = 'auto';
            initSourcePreviewEvents();
            video.load();
            nudgePreviewFrame(video);
            refreshTargetCanvases();
        });
    }

    function sourcePoint(event) {
        const rect = sourceFrame.getBoundingClientRect();
        return {
            x: Math.min(100, Math.max(0, ((event.clientX - rect.left) / rect.width) * 100)),
            y: Math.min(100, Math.max(0, ((event.clientY - rect.top) / rect.height) * 100))
        };
    }

    sourceInteractionSurface.addEventListener('pointerdown', (event) => {
        sourceDragStart = sourcePoint(event);
        sourceInteractionSurface.setPointerCapture(event.pointerId);
    });

    sourceInteractionSurface.addEventListener('pointermove', (event) => {
        if (!sourceDragStart) {
            return;
        }
        const point = sourcePoint(event);
        const layer = verticalLayers[activeLayerIndex];
        layer.sourceX = Math.round(Math.min(sourceDragStart.x, point.x));
        layer.sourceY = Math.round(Math.min(sourceDragStart.y, point.y));
        layer.sourceWidth = Math.max(1, Math.round(Math.abs(point.x - sourceDragStart.x)));
        layer.sourceHeight = Math.max(1, Math.round(Math.abs(point.y - sourceDragStart.y)));
        fitRect(layer, 'source');
        updateLayerInputs();
        renderSourceSelection();
        serializeLayers();
    });

    sourceInteractionSurface.addEventListener('pointerup', (event) => {
        sourceDragStart = null;
        sourceInteractionSurface.releasePointerCapture(event.pointerId);
    });

    addLayerButton.addEventListener('click', () => {
        const index = verticalLayers.length;
        verticalLayers.push(normalizeLayer({
            name: 'Layer ' + (index + 1),
            sourceX: 0, sourceY: 0, sourceWidth: 100, sourceHeight: 100,
            targetX: 0, targetY: 0, targetWidth: 100, targetHeight: 100
        }, index));
        activeLayerIndex = index;
        renderLayerEditor();
    });

    layerList.addEventListener('click', (event) => {
        const up = event.target.dataset.layerUp;
        const down = event.target.dataset.layerDown;
        const remove = event.target.dataset.layerRemove;
        if (up !== undefined && Number(up) > 0) {
            const index = Number(up);
            [verticalLayers[index - 1], verticalLayers[index]] = [verticalLayers[index], verticalLayers[index - 1]];
            activeLayerIndex = index - 1;
            renderLayerEditor();
        }
        if (down !== undefined && Number(down) < verticalLayers.length - 1) {
            const index = Number(down);
            [verticalLayers[index + 1], verticalLayers[index]] = [verticalLayers[index], verticalLayers[index + 1]];
            activeLayerIndex = index + 1;
            renderLayerEditor();
        }
        if (remove !== undefined && verticalLayers.length > 1) {
            verticalLayers.splice(Number(remove), 1);
            activeLayerIndex = Math.min(activeLayerIndex, verticalLayers.length - 1);
            renderLayerEditor();
        }
    });

    layerList.addEventListener('input', (event) => {
        const index = event.target.dataset.layerName;
        if (index === undefined) {
            return;
        }
        activeLayerIndex = Number(index);
        verticalLayers[Number(index)].name = event.target.value || ('Layer ' + (Number(index) + 1));
        serializeLayers();
        updateLayerInputs();
        renderTargetFrame();
        updateLayerListActiveState();
    });

    layerList.addEventListener('focusin', (event) => {
        const index = event.target.dataset.layerName;
        if (index === undefined) {
            return;
        }
        selectLayer(Number(index), false);
    });

    layersJson.form.addEventListener('submit', serializeLayers);
    verticalEnabled.addEventListener('change', () => {
        serializeLayers();
        if (clipId.value) {
            return;
        }
        layersJson.form.setAttribute('action', projectVerticalAction);
        if (typeof layersJson.form.requestSubmit === 'function') {
            layersJson.form.requestSubmit();
        } else {
            layersJson.form.submit();
        }
    });
    renderLayerEditor();

    function updateClipVerticalButtons() {
        const hasSelectedClip = Boolean(clipId.value);
        saveClipLayoutButton.disabled = !hasSelectedClip;
        regenerateClipVerticalButton.disabled = !hasSelectedClip || !selectedClipReady;
    }

    function submitVerticalForm(action) {
        serializeLayers();
        layersJson.form.setAttribute('action', action);
        if (typeof layersJson.form.requestSubmit === 'function') {
            layersJson.form.requestSubmit();
        } else {
            layersJson.form.submit();
        }
    }

    saveClipLayoutButton.addEventListener('click', () => {
        if (!clipId.value) {
            return;
        }
        submitVerticalForm('/projects/${project.id}/clips/' + clipId.value + '/vertical');
    });

    regenerateClipVerticalButton.addEventListener('click', () => {
        if (!clipId.value || !selectedClipReady) {
            return;
        }
        submitVerticalForm('/projects/${project.id}/clips/' + clipId.value + '/vertical/regenerate');
    });

    function resetClipForm() {
        clipId.value = '';
        clipTitle.value = '';
        description.value = '';
        editingTips.value = '';
        startSeconds.value = '';
        endSeconds.value = '';
        collectionItem.checked = false;
        collectionId.value = '';
        newCollectionName.value = '';
        Object.values(metadataFields).forEach((field) => field.value = '');
        clipFormTitle.textContent = 'Novo trecho';
        clipSubmitButton.textContent = 'Adicionar trecho';
        cancelClipEdit.classList.add('d-none');
        setVerticalPreviewVideo(defaultPreviewUrl, 0);
        selectedClipReady = false;
        verticalEnabled.checked = projectVerticalEnabled;
        loadLayersFromJson(projectLayersJson);
        updateClipVerticalButtons();
    }

    function seekPlayerTo(seconds) {
        if (!player || typeof player.seekTo !== 'function') {
            return;
        }
        player.seekTo(Math.max(0, Number(seconds) || 0), true);
        copyCurrentPreviewFrameToEditor();
    }

    function editClip(row) {
        clipId.value = row.dataset.clipId;
        clipTitle.value = row.dataset.title || '';
        description.value = row.dataset.description || '';
        editingTips.value = row.dataset.editingTips || '';
        startSeconds.value = row.dataset.startSeconds || '';
        endSeconds.value = row.dataset.endSeconds || '';
        collectionItem.checked = row.dataset.collectionItem === 'true';
        collectionId.value = row.dataset.collectionId || '';
        newCollectionName.value = '';
        metadataFields.category.value = row.dataset.category || '';
        metadataFields.thumbnailText.value = row.dataset.thumbnailText || '';
        metadataFields.videoFormat.value = row.dataset.videoFormat || '';
        metadataFields.objectiveVideo.value = row.dataset.objectiveVideo || '';
        metadataFields.initialHook.value = row.dataset.initialHook || '';
        metadataFields.suggestedCaption.value = row.dataset.suggestedCaption || '';
        metadataFields.suggestedTags.value = row.dataset.suggestedTags || '';
        metadataFields.viralScore.value = row.dataset.viralScore || '';
        metadataFields.mainEmotion.value = row.dataset.mainEmotion || '';
        metadataFields.retentionPotential.value = row.dataset.retentionPotential || '';
        metadataFields.commentsPotential.value = row.dataset.commentsPotential || '';
        metadataFields.sharesPotential.value = row.dataset.sharesPotential || '';
        metadataFields.subscribersPotential.value = row.dataset.subscribersPotential || '';
        clipFormTitle.textContent = 'Editar trecho';
        clipSubmitButton.textContent = 'Salvar trecho';
        cancelClipEdit.classList.remove('d-none');
        selectedClipReady = row.dataset.clipReady === 'true';
        if (row.dataset.verticalEnabled === 'true') {
            verticalEnabled.checked = true;
        } else if (row.dataset.verticalEnabled === 'false') {
            verticalEnabled.checked = false;
        } else {
            verticalEnabled.checked = projectVerticalEnabled;
        }
        loadLayersFromJson(row.dataset.verticalLayersJson || projectLayersJson);
        updateClipVerticalButtons();
        setVerticalPreviewVideo(row.dataset.previewUrl, Number(row.dataset.startSeconds || 0));
        seekPlayerTo(Number(row.dataset.startSeconds || 0));
        clipTitle.focus();
    }

    document.querySelectorAll('.clip-row').forEach((row) => {
        row.addEventListener('click', (event) => {
            if (event.target.closest('[data-ignore-clip-select], a, button, input, video')) {
                return;
            }
            editClip(row);
        });
        row.addEventListener('keydown', (event) => {
            if (event.key === 'Enter' || event.key === ' ') {
                event.preventDefault();
                editClip(row);
            }
        });
    });

    cancelClipEdit.addEventListener('click', resetClipForm);

    function generationStatusText(status) {
        if (status === 'QUEUED') {
            return 'Na fila';
        }
        if (status === 'RUNNING') {
            return 'Processando';
        }
        if (status === 'COMPLETED') {
            return 'Finalizado';
        }
        if (status === 'FAILED') {
            return 'Falhou';
        }
        return 'Sem geracao em andamento';
    }

    function updateClipRows(clips) {
        document.querySelectorAll('.clip-row').forEach((row) => row.classList.remove('table-info'));
        clips.forEach((clip) => {
            const row = document.getElementById('clip-row-' + clip.id);
            if (row && clip.current) {
                row.classList.add('table-info');
            }
        });
    }

    function renderGenerationStatus(data) {
        if (!data.job) {
            return false;
        }
        generationProgress.classList.remove('d-none');
        generationStatusLabel.textContent = generationStatusText(data.job.status);
        generationMessage.textContent = data.job.status === 'QUEUED' && data.job.queuePosition
            ? (data.job.message || 'Na fila') + ' | Posicao na fila: ' + data.job.queuePosition
            : (data.job.message || '');
        generationBadge.textContent = data.job.status;

        const total = data.totalClips || 0;
        const ready = data.readyClips || 0;
        const percent = data.job.status === 'COMPLETED'
            ? 100
            : (total === 0 ? 0 : Math.round((ready / total) * 100));
        generationProgressBar.style.width = percent + '%';
        generationProgressBar.textContent = percent + '%';
        generationCurrentClip.textContent = total === 0
            ? ''
            : ready + ' de ' + total + ' clip(s) prontos';

        updateClipRows(data.clips || []);

        if (data.job.currentClipId) {
            const current = (data.clips || []).find((clip) => clip.id === data.job.currentClipId);
            if (current) {
                generationCurrentClip.textContent += ' | Atual: ' + current.title
                    + ' (' + current.startSeconds + 's-' + current.endSeconds + 's)';
            }
        }

        if (data.job.error) {
            generationError.textContent = data.job.error;
            generationError.classList.remove('d-none');
        } else {
            generationError.classList.add('d-none');
        }

        if (data.job.status === 'COMPLETED' && percent >= 100) {
            const jobVersion = data.job.updatedAt || data.job.createdAt || 'completed';
            if (sessionStorage.getItem(generationReloadKey) !== jobVersion) {
                sessionStorage.setItem(generationReloadKey, jobVersion);
                setTimeout(() => window.location.reload(), 700);
            }
        }

        return data.job.status === 'QUEUED' || data.job.status === 'RUNNING';
    }

    function pollGenerationStatus() {
        if (!generationProgress) {
            return;
        }
        fetch(generationProgress.dataset.statusUrl, {
            headers: {'Accept': 'application/json'}
        })
            .then((response) => response.ok ? response.json() : null)
            .then((data) => {
                if (!data) {
                    return;
                }
                if (renderGenerationStatus(data)) {
                    setTimeout(pollGenerationStatus, 2000);
                }
            })
            .catch(() => setTimeout(pollGenerationStatus, 5000));
    }

    pollGenerationStatus();
</script>
</body>
</html>

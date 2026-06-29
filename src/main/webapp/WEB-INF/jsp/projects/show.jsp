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
    <c:if test="${projectUpdated}">
        <div class="alert alert-success">Projeto atualizado.</div>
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
                        <c:when test="${empty clips}">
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
                            <th>Inicio</th>
                            <th>Fim</th>
                            <th>Status</th>
                            <th>Arquivo</th>
                            <th>Acoes</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach items="${clips}" var="clip">
                            <tr class="clip-row"
                                id="clip-row-${clip.id}"
                                role="button"
                                tabindex="0"
                                data-clip-id="${clip.id}"
                                data-title="<c:out value='${clip.title}'/>"
                                data-description="<c:out value='${clip.description}'/>"
                                data-editing-tips="<c:out value='${clip.editingTips}'/>"
                                data-start-seconds="${clip.startSeconds}"
                                data-end-seconds="${clip.endSeconds}">
                                <td><c:out value="${clip.title}"/></td>
                                <td class="small text-secondary"><c:out value="${clip.description}"/></td>
                                <td class="small text-secondary"><c:out value="${clip.editingTips}"/></td>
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
                                                <div class="d-flex flex-wrap gap-2">
                                                    <a class="btn btn-outline-info btn-sm"
                                                       href="/projects/${project.id}/clips/${clip.id}/download">Baixar</a>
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
    const generationProgress = document.getElementById('generationProgress');
    const generationStatusLabel = document.getElementById('generationStatusLabel');
    const generationMessage = document.getElementById('generationMessage');
    const generationBadge = document.getElementById('generationBadge');
    const generationProgressBar = document.getElementById('generationProgressBar');
    const generationCurrentClip = document.getElementById('generationCurrentClip');
    const generationError = document.getElementById('generationError');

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

    function sanitizeTimeField(field) {
        field.value = field.value.replace(/\D/g, '');
    }

    [startSeconds, endSeconds].forEach((field) => {
        field.addEventListener('paste', () => {
            setTimeout(() => sanitizeTimeField(field), 0);
        });
        field.addEventListener('input', () => sanitizeTimeField(field));
    });

    function resetClipForm() {
        clipId.value = '';
        clipTitle.value = '';
        description.value = '';
        editingTips.value = '';
        startSeconds.value = '';
        endSeconds.value = '';
        clipFormTitle.textContent = 'Novo trecho';
        clipSubmitButton.textContent = 'Adicionar trecho';
        cancelClipEdit.classList.add('d-none');
    }

    function seekYoutubeTo(seconds) {
        if (!player || typeof player.seekTo !== 'function') {
            return;
        }
        player.seekTo(seconds, true);
    }

    function editClip(row) {
        clipId.value = row.dataset.clipId;
        clipTitle.value = row.dataset.title || '';
        description.value = row.dataset.description || '';
        editingTips.value = row.dataset.editingTips || '';
        startSeconds.value = row.dataset.startSeconds || '';
        endSeconds.value = row.dataset.endSeconds || '';
        clipFormTitle.textContent = 'Editar trecho';
        clipSubmitButton.textContent = 'Salvar trecho';
        cancelClipEdit.classList.remove('d-none');
        seekYoutubeTo(Number(row.dataset.startSeconds || 0));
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
        generationMessage.textContent = data.job.message || '';
        generationBadge.textContent = data.job.status;

        const total = data.totalClips || 0;
        const ready = data.readyClips || 0;
        const percent = total === 0 ? 0 : Math.round((ready / total) * 100);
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

# Clipper Creator — Design do MVP

> **Data:** 2026-06-28
> **Status:** Aprovado para planejamento
> **Tipo:** SaaS de automação para criadores de conteúdo (MVP)

## Objetivo

Transformar vídeos longos do YouTube em diversos clips MP4 baixáveis. Este NÃO é um editor de vídeos — é a primeira fatia de uma plataforma de automação para creators, streamers e gamers. A arquitetura do MVP deve crescer sem reescrita (legendas, IA, presets verticais, publicação em redes — tudo futuro).

### Fluxo do usuário (objetivo final)

Um usuário consegue: importar um vídeo do YouTube → visualizar → marcar vários trechos → gerar automaticamente vários arquivos MP4 → baixar individualmente ou em ZIP → reabrir o projeto no futuro para criar novos clips sem rebaixar o vídeo.

## Stack obrigatória

- **Backend:** Java 21, Spring Boot, Maven
- **Frontend:** JSP, Bootstrap 5 (tema escuro, responsivo), jQuery — sem SPA
- **Banco:** MySQL
- **Vídeo:** FFmpeg + ffprobe, yt-dlp
- **Infra:** Docker, Docker Compose, alvo Linux ARM64

**Restrições:** sem Redis, sem Kubernetes, sem worker separado. Todo processamento ocorre dentro do próprio Spring Boot, de forma assíncrona.

## Decisões de design (tomadas no brainstorming)

| Tema | Decisão |
| :--- | :--- |
| Autenticação | **Self-registration multi-tenant** (email+senha, Spring Security, BCrypt). Cada usuário vê apenas seus projetos. |
| Estratégia de corte FFmpeg | **Stream copy** (`-c copy`). Rápido e leve. Limitação conhecida documentada abaixo. |
| Status na UI | **Polling AJAX** (jQuery consulta endpoint de status JSON). |
| Qualidade de download | **Cap em 720p** (mp4, merge a/v via ffmpeg). |
| Granularidade de job de export | **Um job por clip** (`CLIP_EXPORT`), falha/retry independentes. |

## Arquitetura

Monólito Spring Boot. Pacote base `com.gazeus.clippercreator`:

```
config/      ApplicationProperties, SecurityConfig, JobExecutorConfig (bean ExecutorService)
controller/  Web (views JSP) + REST de status (JSON)
dto/         Request/response (CreateProjectRequest, ClipDto, StatusResponse, ...)
model/       Entidades JPA: User, Project, Clip, ProcessingJob + enums de status
repository/  Spring Data JPA
service/     ProjectService, ClipService, UserService, StorageService, JobQueueService
youtube/     YtDlpService (encapsula yt-dlp)
ffmpeg/      FfmpegService (encapsula ffmpeg/ffprobe)
jobs/        DownloadJobHandler, ClipExportJobHandler + runner
storage/     resolução de caminhos sob /storage
util/        ProcessRunner — único wrapper de ProcessBuilder (stdout/stderr/log)
```

**Princípio-chave — isolamento de processos externos:** `ProcessRunner` é o **único** ponto do sistema que instancia `ProcessBuilder`. `YtDlpService` e `FfmpegService` o consomem. Controllers nunca executam comandos externos. Trocar a estratégia de corte (ex.: stream copy → re-encode) é mudança em um único arquivo (`FfmpegService`).

## Modelo de dados

Arquivos de vídeo **nunca** ficam no banco — apenas caminhos.

### User
`id`, `email` (UNIQUE), `passwordHash`, `createdAt`

### Project
`id`, `userId` (FK → User), `title`, `youtubeUrl`, `status`, `videoPath`, `thumbnailPath`, `duration`, `resolution`, `createdAt`, `updatedAt`

### Clip
`id`, `projectId` (FK → Project), `name`, `startTime`, `endTime`, `status`, `outputFile`, `createdAt`

### ProcessingJob
`id`, `projectId` (FK → Project), `clipId` (opcional, FK → Clip), `type`, `status`, `progress`, `startedAt`, `finishedAt`, `error`

A tabela `ProcessingJob` existe desde já mesmo havendo poucos tipos, pensando nas funcionalidades futuras (`type` extensível).

Ownership de Clip e Job é derivado via Project. **Toda query é filtrada pelo usuário logado.**

### Enums de status

- **ProjectStatus:** `CREATED`, `DOWNLOADING`, `READY`, `PROCESSING`, `DONE`, `ERROR`
- **ClipStatus:** `CREATED`, `PROCESSING`, `DONE`, `ERROR`
- **JobStatus:** `PENDING`, `RUNNING`, `DONE`, `ERROR`
- **JobType:** `DOWNLOAD`, `CLIP_EXPORT`

## Processamento assíncrono

- `JobQueueService` mantém um `ExecutorService` de thread única (`maxConcurrentJobs=1`) → fila FIFO global entre todos os usuários.
- Enfileirar um job **não bloqueia** o request HTTP. O handler persiste as transições `PENDING → RUNNING → DONE/ERROR` e atualiza `progress`.
- **Um job por clip:** ao clicar *Gerar Clips*, cada Clip em `CREATED` é enfileirado como um job `CLIP_EXPORT` independente.
- **Recuperação de crash:** no startup da aplicação, jobs órfãos em `RUNNING`/`PENDING` (interrompidos por restart do container) são marcados como `ERROR`, evitando estado fantasma.

## Pipeline de vídeo

### Download (yt-dlp)
1. yt-dlp baixa o melhor formato mp4 **até 720p** (merge de vídeo+áudio via ffmpeg) → `/storage/videos/{projectId}/original.mp4`.
2. Thumbnail → `/storage/videos/{projectId}/thumb.jpg`.
3. `ffprobe` extrai duração e resolução.
4. Project: `CREATED → DOWNLOADING → READY` (ou `ERROR`).

### Corte (FFmpeg, stream copy)
- `ffmpeg -ss {start} -to {end} -i original.mp4 -c copy clips/clip-00N.mp4`.
- Clip: `CREATED → PROCESSING → DONE` (ou `ERROR`).

> ⚠️ **Limitação conhecida (stream copy):** o início do corte snapa ao keyframe anterior mais próximo, podendo deslocar alguns segundos do ponto exato marcado. Aceitável para o MVP. Migração futura para re-encode (corte exato por frame) é mudança localizada em `FfmpegService`.

## Camada web & status

### Telas (JSP + Bootstrap 5 dark, responsivo)
- **Login / Registro**
- **Novo Projeto:** título + link do YouTube → ao importar, cria Project, salva no banco, enfileira job de download.
- **Tela do Projeto:** thumbnail, título, duração, status, player HTML5, timeline, lista de clips, botão *Adicionar clip*, botão *Gerar Clips*.
- **Histórico:** lista de projetos do usuário (nome, miniatura, data, quantidade de clips, status, abrir, excluir).

### Player & timeline
- Play/pause, tempo atual, duração, timeline.
- Botões *Definir início* / *Definir fim*. Ao ter início e fim válidos (`fim > início`), `POST` AJAX cria automaticamente um Clip.
- Lista de clips permite editar nome/tempos e excluir.

### Status (polling AJAX)
- `GET /projects/{id}/status` → JSON com status do projeto e lista de clips (status + progress).
- jQuery faz poll a cada ~3s enquanto houver algo em `DOWNLOADING`/`PROCESSING`; para quando tudo estabiliza.

### Downloads
- Download individual por clip concluído.
- **Download ZIP** de todos os clips do projeto (streaming, sem materializar o ZIP inteiro em memória).

### Histórico — exclusão
- Excluir projeto remove registros e arquivos relacionados em `/storage`.
- Bloquear exclusão de projeto com job em processamento.

## Autenticação

- Spring Security com form login.
- Self-registration: email + senha, hash BCrypt.
- Rotas de projeto exigem login e validam ownership do recurso.
- Base pronta para freemium/PRO (limites de uso — CC-07) no futuro.

## Erros & logs

- Handlers de job capturam exceções → persistem `error` (mensagem + trecho relevante de stderr) no `ProcessingJob` e marcam status `ERROR`.
- stdout/stderr completos de yt-dlp/ffmpeg salvos em `/storage/videos/{projectId}/logs/`.
- Erros técnicos persistidos para reduzir suporte manual.

## Storage

```
/storage
  /videos
    /{projectId}
      original.mp4
      thumb.jpg
      /clips
        clip-001.mp4
        clip-002.mp4
      /logs
```

`ApplicationProperties`: `storagePath`, `ffmpegPath`, `ytdlpPath`, `maxConcurrentJobs`.

## Docker

- `Dockerfile` com base ARM64, Java 21, **ffmpeg e yt-dlp embutidos**.
- `docker-compose.yml`: serviço app + MySQL + volume persistente para `/storage`.

## Testes

- **Unit:** services com `ProcessRunner` mockado; validação de clip (`fim > início`); construção de caminhos no `StorageService`.
- **Integração:** repositórios (Spring Data JPA) e controllers (MockMvc + spring-security-test, incluindo verificação de ownership).
- **Binários externos:** yt-dlp/ffmpeg ficam atrás de interfaces e são mockados nos testes; teste de fumaça opcional roda apenas se os binários existirem no ambiente.

## Preparação para o futuro (NÃO implementar no MVP)

A arquitetura prepara, sem implementar agora: presets de layout vertical, recorte de webcam, zoom inteligente, legendas automáticas, IA de melhores momentos, geração de shorts, publicação em YouTube/TikTok/Instagram, thumbnails/títulos/hashtags automáticos, múltiplos formatos de export.

Pontos de extensão: `ProcessingJob.type` extensível + novos handlers de job; `FfmpegService` isolado; auth multi-tenant pronta para planos pagos.

## Fora de escopo do MVP

Landing de validação (CC-01), enforcement de limites freemium (CC-07), export vertical (CC-09), legendas (CC-11), presets (CC-08), IA (CC-12), publicação automática (CC-13), retenção/limpeza automática de storage.

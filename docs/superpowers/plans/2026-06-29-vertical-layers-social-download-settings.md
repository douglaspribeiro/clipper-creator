# Planejamento: videos verticais, layers, redes sociais e qualidade de download

## Objetivo

Permitir que o usuario gere cortes em formato vertical sem depender de conhecimento tecnico. A primeira versao entrega configuracao de layout vertical para os layers `video principal` e `camera`, com opcoes por projeto ou globais do usuario. Legendas, estilos avancados e automacoes de publicacao entram em fases seguintes.

## Entrega v1

- Configuracao global por usuario:
  - qualidade padrao de download do YouTube: 720p ou 1080p;
  - layout vertical padrao com dois layers: video principal e camera;
  - conexoes sociais como preparacao para publicacao.
- Configuracao por projeto:
  - ativar/desativar exportacao vertical;
  - editar posicao e tamanho dos layers em percentual da tela vertical;
  - salvar layout apenas no projeto ou salvar como padrao global.
- Geracao:
  - usar a qualidade padrao do usuario no `yt-dlp`;
  - quando vertical estiver ativo, exportar em 1080x1920 com `ffmpeg` compondo os layers;
  - quando vertical estiver desligado, manter o fluxo atual de corte rapido.

## Fora da v1

- Legendas, templates visuais, safe areas e estilos de legenda.
- Deteccao automatica real de camera/falante.
- Upload real para Instagram, YouTube e TikTok. A v1 prepara tela, dados e botoes, mas as chamadas OAuth/API ficam para a feature de publicacao.

## Experiencia do usuario

Na tela do projeto, o usuario ve uma secao "Video vertical" com controles simples: liga/desliga, presets rapidos e campos numericos de esquerda/topo/largura/altura. O texto usa termos visuais e evita linguagem de ffmpeg. Ao salvar, o usuario escolhe:

- `Salvar neste projeto`: afeta apenas o projeto aberto.
- `Salvar como meu padrao`: salva no projeto e atualiza o padrao global para projetos futuros.

Na tela "Configuracoes", o usuario escolhe 720p/1080p como padrao de download e informa quais redes pretende conectar. A publicacao real sera ativada depois por OAuth.

## Modelo de dados

- `user_video_settings`: qualidade de download e layout vertical padrao do usuario.
- `user_social_accounts`: configuracao inicial por plataforma.
- Novas colunas em `projects`: snapshot do layout vertical usado pelo projeto.

## Sequencia tecnica

1. Criar migracao Flyway para preferencias globais, redes sociais e colunas de projeto.
2. Criar entidades, repositorios e servicos de configuracao.
3. Expor tela `/settings` para qualidade de download e redes.
4. Adicionar formulario de layout vertical em `/projects/{id}`.
5. Aplicar qualidade de download no `yt-dlp`.
6. Aplicar layout vertical no `ffmpeg` quando ativo.
7. Adicionar testes unitarios para comandos de download/exportacao.

## Riscos

- A composicao v1 usa o mesmo arquivo de video como origem dos dois layers. Quando houver uma fonte de camera separada, a composicao deve aceitar multiplas entradas.
- Exportacao vertical recodifica video e sera mais lenta que o corte atual com `-c copy`.
- Publicacao social exigira revisao de permissao, OAuth, webhooks/callbacks e armazenamento seguro de tokens.

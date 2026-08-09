# Tasks: Docker Project Setup

## Tasks

- [ ] 1. Criar docker-compose.yml
  - [ ] 1.1 Mover `docker-compose.yml` da raiz para `docker/docker-compose.yml`
  - [ ] 1.2 Atualizar serviço `postgres` com variáveis configuráveis
  - [ ] 1.3 Atualizar serviço `ollama` (manter suporte GPU)
  - [ ] 1.4 Atualizar serviço `ollama-pull` com modelos configuráveis (`qwen3`, `nomic-embed-text`)
  - [ ] 1.5 Adicionar serviço `backend` com profile `full`
  - [ ] 1.6 Adicionar serviço `frontend` com profile `full`
  - _Requirements: 1.1, 2.1–2.6, 3.1–3.6, 4.1–4.5, 5.1–5.5_

- [ ] 2. Criar .env.example
  - [ ] 2.1 Criar `docker/.env.example` com todas as variáveis documentadas
  - _Requirements: 6.1, 6.2, 6.3_

- [ ] 3. Criar nginx config
  - [ ] 3.1 Criar `docker/nginx/default.conf` para frontend em produção
  - _Requirements: 5.5_

- [ ] 4. Testar
  - [ ] 4.1 Verificar `cd docker && docker compose up -d` sobe apenas infra
  - [ ] 4.2 Verificar `cd docker && docker compose --profile full up -d` sobe tudo
  - [ ] 4.3 Verificar healthchecks funcionam
  - [ ] 4.4 Verificar download de modelos
  - _Requirements: todos_

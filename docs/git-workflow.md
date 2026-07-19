# Fluxo Git

## Branches

| Branch | Uso |
|--------|-----|
| `main` | Estável — **somente via merge de PR** |
| `feat/*` | Features |
| `fix/*` | Correções |
| `chore/*` | Infra / docs / tooling |

## Regras

1. Nunca `git push origin main` com commits de feature
2. Abrir PR → `main`
3. Tag anotada na release (`v0.3.0`, …)
4. GitHub Release apontando para a tag

## Tags atuais

- `v0.1.0` — bootstrap
- `v0.2.0` — dashboard overview
- `v0.3.0` — bloqueio + rastreios + docker/docs

## Exemplo

```bash
git checkout -b feat/minha-feature
# ... commits ...
git push -u origin HEAD
gh pr create --base main --head feat/minha-feature
```

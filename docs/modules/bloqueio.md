# Módulo: Bloqueio de Atendimento

## Dados

Tabela `bloqueio_atendimento` (database `postgres`): `telefone`, `atendente`, `instancia`.

## Regras BR

- Ao criar: 2 linhas (com 9 e sem 9 após o DDD), `atendente=true`
- Ao listar: só a variante **com 9**
- Ao excluir: remove o **par** completo

## API

Ver [sync.md](../sync.md#bloqueio-de-atendimento).

## UI

`/dashboard/bloqueio` — formulário com DDI/bandeiras (`react-phone-number-input`, BR default) + lista responsiva.

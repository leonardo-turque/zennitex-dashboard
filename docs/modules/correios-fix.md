# Correios — rota de correção (GTW-012 / API 87)

## Sintoma
`POST /token/v1/autentica` funciona, mas
`GET /srorastro/v1/objetos/{codigo}` retorna **403 GTW-012** (API restrita).

## Causa
O CNPJ autenticado (categoria `Id0`) **não tem contrato da API SRO (id 87)**.

## Como corrigir
1. Acesse https://meucorreios.correios.com.br (ou portal do desenvolvedor CWS)
2. Contrate / habilite a API **SRO Rastro** (API 87) para o CNPJ `CORREIOS_USUARIO`
3. Se usar **cartão de postagem** ou **contrato**, autentique com o endpoint adequado:
   - `/token/v1/autentica/cartaopostagem`
   - `/token/v1/autentica/contrato`
4. Reinicie o backend e teste com um código real, ex.: `AD707622508BR`

## Enquanto isso
O dashboard consulta Melhor Rastreio como fallback e sempre devolve o link público:
`https://rastreamento.correios.com.br/app/index.php?objeto={CODIGO}`

Melhor Envio continua **independente** (`MELHOR_ENVIO_ACCESS_TOKEN`).

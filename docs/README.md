# Gen QR - GQR

Documentação técnica e funcional do projecto.

Estado em 30/11/2026: motor Python, Gateway Go e integração Firebase implementados; fase 5 em validação. As interfaces cliente e os respectivos documentos de UX representam a próxima fase, não funcionalidades disponíveis. Ver [guia de validação da fase 5](../LEIA-ME-fase5.md).

## Documentação geral

- [Requisitos](requisitos.md)
- [Arquitectura](arquitectura.md)
- [Modelo de dados](modelo-de-dados.md)
- [Segurança](seguranca.md)
- [Concorrência](concorrencia.md)
- [Testes](testes.md)
- [CI/CD](ci-cd.md)
- [Gestão de configuração](gestao-de-configuracao.md)
- [Observabilidade](observabilidade.md)
- [Roadmap](roadmap.md)

## API

- [Documentação da API](api/README.md)
- [Contratos OpenAPI](../packages/api-contracts/README.md)

## Motor QR

- [README do serviço](../services/qr-engine/README.md)
- [Renderização](motor-qr/renderizacao.md)
- [Desempenho](motor-qr/desempenho.md)
- [Validação](motor-qr/validacao.md)
- [Encerramento da fase 4](motor-qr/fase-4-final.md)
- [README Gateway](../services/api-gateway/README.md)

## Interface e experiência do utilizador

- [Directrizes UI/UX](ui-ux/directrizes.md)
- [Sistema de design](sistema-de-design/README.md)

## Decisões de arquitectura

- [ADR](adr/README.md)

# Gen QR Android — UX V4

## Base e âmbito

Branch de origem: feat/android; SHA actualizado após pull/fetch: 0420125d7a7f7830085dd19ffa735518edf7d6bf. A árvore Android coincide com a entrega V3 anterior. As alterações foram transferidas para uma cópia isolada dessa revisão, sem substituir modificações locais. Não houve commit, push, merge ou deployment. Nenhum ficheiro do Website, Gateway ou motor foi alterado.

## Alterações candidatas

| Área | Implementação | Validação ainda necessária |
|---|---|---|
| Preview | Área persistente fora do scroll, compactação com teclado, expansão, debounce/invalidação existentes, supressão de alterações iguais | Scroll, teclado, rotação, concorrência |
| Logótipo | Photo Picker, PNG/JPEG, miniatura, nome, substituir/remover, marca Gen QR, validação de bytes/dimensões e correcção H | Picker real, transparência, QR descodificado |
| Gradientes | 2–8 cores, adicionar/remover e reordenar intermédias, conservar valores em sólido, posições equidistantes | Serialização e renderização real |
| Margem | Contrato inteiro em módulos, valores 0/1 preservados | Decimais dependem de evolução autorizada do motor |
| Localização | MapLibre Native, estilo OpenFreeMap HTTPS, ciclo de vida, marcador, pesquisa, localização aproximada, confirmação e estado de erro | Renderização e gestos reais; diagnóstico causal do WebView não confirmado |
| Telefone/SMS | libphonenumber, E.164, região, número nacional, validação por país, caracteres e contactos | Contact Picker real e leitores SMS |
| Email | Sintaxe, IDN, rejeição de espaços e formatos inválidos | Testes unitários e geração |
| Wi-Fi | SSID/segurança disponível por API pública, permissões em contexto, senha manual, ícone corrigido | Dispositivo, redes abertas/protegidas, recusa de permissões |
| Histórico | Desserialização e miniaturas fora da main thread, lista lazy, métricas Debug sem conteúdo | Medições antes/depois |

Não há evidência de regressão física nem garantia de legibilidade universal do QR com logótipo. A interface não está aprovada.

## Mapa

O código anterior usava WebView com recursos Leaflet locais e tiles OSM. Inspecção estática não permite distinguir falha de rede, GPU, dimensão, CSP ou lifecycle no aparelho. Não se repetiu uma alteração de invalidateSize: a nova solução substitui o caminho de renderização por mapa nativo.

| Alternativa | Chave/billing | Considerações |
|---|---|---|
| Leaflet + OSM | Sem chave para tiles públicos | WebView, política de tiles, cache e atribuição; não é serviço ilimitado |
| MapLibre + OpenFreeMap | Sem chave/billing no serviço público | Biblioteca nativa BSD-2-Clause, estilo vectorial, atribuição OSM/OpenMapTiles, dependência externa sem SLA contratado |
| Google Maps Android | Chave e billing activado | Serviço gerido, quotas e possíveis custos; não seleccionado |

Fontes: <https://developers.google.com/maps/documentation/android-sdk/usage-and-billing>; <https://maplibre.org/maplibre-native/docs/book/android/>; <https://openfreemap.org/>; <https://operations.osmfoundation.org/policies/tiles/>

Se for escolhida futuramente a opção Google: criar projecto Cloud, activar Maps SDK for Android e billing, gerar chave restrita ao SDK e à aplicação mz.gqr.android com SHA-1 obtido por :app:signingReport. Configurar localmente fora do Git; nenhuma chave é necessária nesta implementação.

## Privacidade e limitações do contrato

Não se lê a senha Wi-Fi. Android disponibiliza SSID e informação de segurança sob condições de permissão; redes protegidas exigem introdução manual. Não se utilizam APIs privilegiadas. A nota removida do formulário permanece coberta pela política de privacidade. O logótipo próprio é enviado ao serviço de geração.

O contrato do logótipo recebe padding inteiro de 0–4 módulos; o editor continua a expor 0/1. Não há conversão fictícia de valores fraccionários. Limites do logótipo: 512 KiB, 2048 px, PNG/JPEG íntegro, escala até 20%; estes limites não substituem verificação de leitura independente.

## Dependências novas

* org.maplibre.gl:android-sdk:11.8.0 — BSD-2-Clause.
* com.googlecode.libphonenumber:libphonenumber:9.0.45 — Apache-2.0.
* Nenhuma actualização de Gradle, AGP, Kotlin ou SDK.

## Desempenho

Não existem números comparáveis medidos no dispositivo. Logs Debug GqrPerf disponibilizam reuse_dispatch_ms (despacho local) e preview_request_ms (pedido de preview); não são equivalentes a tempo de frame apresentado. Medir também até primeiro frame visível em condições iguais. Não se afirma melhoria quantitativa.

## Integração

Aplicar apenas ZIP OU patch na raiz do repositório, após verificar SHA e git status. Ver instruções no documento de validação. Lista exacta de ficheiros consta do patch e manifesto do ZIP.

Commits sugeridos (não executados): validação de contactos/email; picker/logótipo e gradientes; preview persistente; mapa nativo e permissões; Wi-Fi e privacidade; optimização histórico/instrumentação; documentação/testes.

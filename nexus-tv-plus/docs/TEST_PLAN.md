# Plano de testes

## Automação

Execute `gradle testDebugUnitTest assembleDebug` na pasta nexus-tv-plus. PlaylistTest contém sete casos de JVM para metadados e BOM, entradas inválidas, duplicatas com favorito, rejeição de lote vazio, distinção entre HLS e lista de canais, limite de bytes e limite de itens. O relatório local fica em app/build/reports/tests/testDebugUnitTest/index.html.

## Roteiro em aparelho

| Caso | Procedimento | Resultado esperado |
| --- | --- | --- |
| R01 | Abrir sem internet e reproduzir o teste. | Clipe de 12 s com marcador móvel e pulsos de áudio, sem conta. |
| R02 | Carregar M3U próprio com dois itens HTTPS e um inválido. Repetir a importação. | Dois itens únicos. O inválido não é reproduzível. |
| R03 | Marcar um favorito, buscar pelo grupo, fechar e reabrir o app. | O item permanece nos favoritos e aparece na busca. |
| R04 | Reproduzir mídia própria, suspender o app, retornar, interromper a rede e tentar novamente. | Sem áudio em segundo plano, opção de recuperar ou voltar. |
| R05 | Enviar arquivo vazio, manifesto HLS e arquivo acima de 1 MiB. Cancelar a exclusão e depois confirmar. | Biblioteca preservada até a confirmação e vazia após reabrir. |
| R06 | Percorrer as abas em TV com o direcional e repetir em tela estreita com toque. | Foco visível, controles alcançáveis e nenhuma dependência de mouse. |

Registrar modelo, sistema, versão do app, tipo de mídia e resultado. Usar dados de teste sem credenciais. Antes da distribuição, testar também troca de orientação, migração, pouca memória, falha do Keystore e interrupção durante a escrita.

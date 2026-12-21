# Matriz de requisitos

“Em código” indica uma função implementada que ainda deve passar pelos testes de dispositivo.

| ID | Estado | Critério observável |
| --- | --- | --- |
| R01 | Em código | Abrir sem cadastro e chegar ao teste local sem internet. |
| R02 | Em código | Importar arquivo UTF-8 ou colar texto, reconhecer EXTINF e grupo, ignorar entradas incompatíveis e deduplicar por URL. |
| R03 | Em código | Buscar por nome ou grupo, favoritar, reiniciar e reencontrar o item. |
| R04 | Em código | Abrir vídeo internamente, pausar ao sair do primeiro plano, tentar novamente após erro e voltar ao menu. |
| R05 | Em código | Manter dados após importação vazia e pedir confirmação antes de apagar a biblioteca. |
| R06 | Parcial | Usar todo o fluxo por toque ou direcional. Confirmar alcance, retorno do foco e teclado em TV física. |
| R07 | Planejado | Atualizar catálogo assinado sem mesclar listas privadas nem reiniciar o player. |
| R08 | Planejado | Agrupar filmes e séries, manter progresso de VOD e associar programação XMLTV. |
| R09 | Planejado | Ativar modo ambiente configurável e sinalizar clima ou notícias desatualizados. |
| R10 | Planejado | Diagnosticar cada módulo, limitar tentativas e recuperar versões válidas sem apagar favoritos. |
| R11 | Planejado | Distribuir APK de lançamento assinado após testes de atualização e compatibilidade. |

A [matriz de testes](TEST_PLAN.md) cobre a primeira entrega. Recursos planejados exigem critérios adicionais ao entrar em desenvolvimento.

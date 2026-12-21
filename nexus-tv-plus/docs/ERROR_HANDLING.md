# Falhas e recuperação

| Situação | Comportamento atual |
| --- | --- |
| Lista vazia ou sem HTTPS válido | Manter a biblioteca e avisar o usuário. |
| Entradas válidas e inválidas juntas | Mesclar só as válidas e mostrar a quantidade processada. |
| Arquivo acima do limite ou erro de gravação | Cancelar a operação e manter o estado anterior. |
| Biblioteca ilegível | Bloquear importação e oferecer nova leitura ou exclusão confirmada. |
| Seletor de arquivos ausente | Orientar a colagem de texto. |
| Erro do player | Oferecer nova tentativa manual ou retorno sem exibir a URL. |

## Política futura de rede

Tratar 400 com revisão dos parâmetros, 401 com revisão de acesso e 403 com indicação de restrição. Para 404, verificar alternativa autorizada equivalente. Em 408, 500 e 503, limitar tentativas e usar atraso progressivo com variação. Em 429, respeitar Retry-After. Interromper repetições diante de falhas persistentes e separar o estado de cada provedor.

Diagnosticar DNS sem expor endereços privados e recusar TLS inválido. Para codec incompatível, oferecer formato autorizado alternativo. Sob pressão de memória, descartar imagens e recursos ociosos antes de comprometer dados. Manter clima com horário da última leitura, isolar feeds de notícias inválidos e rejeitar atualizações inválidas. Os códigos HTTP ainda não têm telas específicas.

# Catálogo e sincronização

A versão inicial vem sem canais oficiais, filmes ou séries. O teste local tem finalidade de diagnóstico. Uma lista particular é lida uma vez por importação. Os campos reconhecidos são URL, nome depois da vírgula em EXTINF e group-title. Um manifesto HLS contendo diretivas EXT-X deve ser aberto pelo endereço HTTPS do próprio manifesto.

## Candidatos para análise futura

Prioridade de pesquisa para Globo Minas, Globo São Paulo, Globo Rio de Janeiro, SBT, Record, Band, SBT Minas, Record Minas e Band Minas. Avaliar ainda RedeTV!, TV Brasil, Rede Minas, TV Cultura, TV Aparecida, Canção Nova, Rede Vida, TV Câmara, TV Senado e TV Justiça. Nenhuma dessas referências indica autorização, validação ou disponibilidade.

## Protocolo proposto

O catálogo remoto terá versão, compatibilidade mínima, data, origem, região, identificadores estáveis de canal e transmissão, evidência de autorização e assinatura. Validar assinatura, versão e estrutura antes de ativar um lote. Aplicar a troca de versão de forma atômica. Em falha, manter a última versão válida e preservar a sessão de reprodução, exceto quando for necessário interromper um acesso revogado.

| Tarefa futura | Frequência inicial desejada |
| --- | --- |
| Catálogo oficial e verificação de versão do aplicativo | Ao abrir |
| Listas remotas autorizadas pelo usuário | Ao abrir e a cada 6 horas |
| Verificação de fontes, biblioteca VOD e EPG | A cada 6 horas |
| Descoberta autorizada de emissoras | Diária |
| Clima | 30 minutos |
| Notícias | 10 minutos em primeiro plano |

As metas dependem dos limites do provedor, ajustes do usuário e restrições do sistema operacional. Para priorizar alternativas, medir idioma, país, categoria, resolução, estabilidade, compatibilidade e histórico de erros.

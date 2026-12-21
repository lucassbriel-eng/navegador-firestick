# TV aberta pela internet

O único player web pré-configurado é o [Cultura Play](https://culturaplay.tvcultura.com.br/channels/14). Rede Minas e Band Minas ficam fora do guia e da busca. A Band nacional e a Band Rio são distintas da afiliada mineira.

## Sintonia local opcional

O TV Aberta consulta três revisões do GitHub após confirmação do usuário.

- [iptv-org](https://github.com/iptv-org/iptv/blob/eaf2e5fe2419d0aabd601b3c728d339d95f5fceb/streams/br.m3u)
- [CatTV](https://github.com/SamuelSantos-R/cattv-playlist/blob/9a46d0fbb047adcbb1726fd6d2323388551464c6/playlist/br.m3u)
- [IPTV Brasil](https://github.com/walacesssantos-TCX/iptv-brasil/blob/53f0f231e41820d82a7f60c1278e1eeab40d5e47/canais.m3u)

Cada arquivo precisa conter candidatos HLS por HTTPS para Globo, SBT e Record. Um índice incompleto é descartado antes de combinar os resultados. A presença de um nome não comprova disponibilidade nem autorização. Os testes de vídeo são feitos no aparelho. Os sinais encontrados ficam na biblioteca local.

O filtro usa uma seleção explícita de identificadores de TV aberta. Na busca rápida, alterna Globo, SBT e Record, incluindo afiliadas, até obter um sinal reproduzível por rede ou esgotar as opções. A busca completa testa os identificadores separadamente. Cada identificador admite até cinco endereços HLS HTTPS. O tempo máximo é de 10,5 segundos por tentativa. É necessário renderizar um quadro, reconhecer vídeo ao vivo e avançar por 1,5 segundo. Não há garantia de continuidade, de áudio ou de correspondência entre o conteúdo e o nome informado pela lista.

Se houver resultado, a sintonia rápida substitui as três redes. A busca individual substitui somente a rede selecionada. A sintonia completa com resultados substitui o lote anterior, inclusive ao salvar parcialmente. Uma busca vazia ou cancelada conserva a biblioteca. O aplicativo mantém as importações manuais separadas dos resultados. O guia dá prioridade ao sinal nativo em caso de nomes iguais.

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

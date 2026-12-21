# TV aberta pela internet

A tela inicial abre os players nas páginas das emissoras. Não extrai nem redistribui fluxos de mídia. Em 21/12/2026 os três players exibiram imagem no navegador de teste. Ainda falta validar a reprodução em cada modelo de TV e Fire Stick.

| Emissora | Origem | Acesso |
| --- | --- | --- |
| TV Cultura | [Cultura Play](https://culturaplay.tvcultura.com.br/channels/14) | Player de incorporação publicado pelo serviço |
| Rede Minas | [Rede Minas](https://redeminas.tv/aovivo/) | Página da emissora com seu player |
| Band Minas | [Band](https://www.band.com.br/ao-vivo/band-minas-gerais) | Página regional com seu player |

## Sintonia local opcional

A busca combina [CatTV](https://github.com/SamuelSantos-R/cattv-playlist/blob/9a46d0fbb047adcbb1726fd6d2323388551464c6/playlist/br.m3u) e [iptv-org](https://github.com/iptv-org/iptv/blob/577790691b369b4393dd25ca5e2422f5005d6a0d/streams/br.m3u) com revisões fixas. As duas listas compartilham origens. O app remove URLs repetidas por identificador e aceita a resposta de um índice se o outro falhar. Plugins do Kodi ficam de fora. A inclusão na lista não comprova autorização ou disponibilidade.

O filtro usa uma seleção explícita de identificadores de TV aberta. Na busca rápida, alterna Globo, SBT e Record, incluindo afiliadas, até obter um sinal reproduzível por rede ou esgotar as opções. A busca completa testa os identificadores separadamente. Cada identificador admite até cinco endereços HLS HTTPS. O tempo máximo é de 10,5 segundos por tentativa. É necessário renderizar um quadro, reconhecer vídeo ao vivo e avançar por 1,5 segundo. Não há garantia de continuidade, de áudio ou de correspondência entre o conteúdo e o nome informado pela lista.

Uma sintonia rápida atualiza apenas os nomes encontrados. A sintonia completa com resultados substitui o lote anterior, inclusive ao salvar parcialmente. Uma busca vazia ou cancelada conserva a biblioteca. O aplicativo mantém as importações manuais separadas dos resultados. A guia dá prioridade ao sinal nativo em caso de nomes iguais.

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

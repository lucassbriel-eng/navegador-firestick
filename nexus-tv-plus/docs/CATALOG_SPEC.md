# TV aberta pela internet

A tela inicial abre os players nas páginas das emissoras. Não extrai nem redistribui fluxos de mídia. Em 21/12/2026 os três players exibiram imagem no navegador de teste. Ainda falta validar a reprodução em cada modelo de TV e Fire Stick.

| Emissora | Origem | Acesso |
| --- | --- | --- |
| TV Cultura | [Cultura Play](https://culturaplay.tvcultura.com.br/channels/14) | Player de incorporação publicado pelo serviço |
| Rede Minas | [Rede Minas](https://redeminas.tv/aovivo/) | Página da emissora com seu player |
| Band Minas | [Band](https://www.band.com.br/ao-vivo/band-minas-gerais) | Página regional com seu player |

## Sintonia local opcional

A busca importa no aparelho uma [revisão da lista brasileira do iptv-org](https://github.com/iptv-org/iptv/blob/577790691b369b4393dd25ca5e2422f5005d6a0d/streams/br.m3u). A revisão fixa evita mudanças silenciosas nos destinos. A lista de identificadores em TuningCatalog.kt limita os candidatos a canais abertos de programação geral, cultura e emissoras regionais. Canais dedicados a religião, política e TV paga estão fora da seleção. O filtro é por emissora e não classifica programas individuais.

O app tenta até três endereços HLS HTTPS por identificador. Cada tentativa tem até 10,5 segundos para apresentar um quadro de vídeo ao vivo com dimensões válidas e avançar pelo menos 1,5 segundo. O primeiro resultado aceito por identificador entra na sintonia. Não há garantia de continuidade, de áudio ou de correspondência entre o conteúdo e o nome informado pela lista.

Uma nova busca com resultados substitui somente o lote sintonizado, inclusive ao salvar parcialmente. Uma busca vazia, interrompida ou cancelada conserva o estado anterior. O comando de exclusão em Importar apaga toda a biblioteca local. A busca não incorpora os endereços ao APK.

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

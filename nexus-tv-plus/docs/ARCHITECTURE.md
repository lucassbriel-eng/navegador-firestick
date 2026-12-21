# Arquitetura

O módulo app reúne a primeira implementação em Kotlin. A Activity abre o Compose e mantém o LibraryModel durante mudanças de configuração. A interface observa LibraryState via StateFlow. As alterações passam por uma operação de cada vez, com leitura e escrita em Dispatchers.IO.

| Componente | Responsabilidade |
| --- | --- |
| MainActivity.kt | Navegação, busca, seleção de arquivo, entrada manual e confirmação de exclusão. |
| Playlist.kt | Regras Kotlin de importação e mesclagem, independentes da interface. |
| LibraryModel.kt | Estado, operações de biblioteca, serialização e arquivo criptografado. |
| Video.kt | Integração entre Compose, PlayerView, ciclo de vida e Media3 ExoPlayer. |

## Evolução prevista

Extrair módulos comuns de rede, dados, segurança, player, cache, diagnóstico e design conforme surgirem consumidores. Separar recursos de TV, listas, descoberta, VOD, EPG, favoritos, histórico, busca, clima, notícias, ambiente e ajustes. Os serviços de catálogo, validação, monitoramento e recuperação devem ter limites independentes.

Avaliar Room/SQLite para consultas paginadas e indexadas, DataStore para preferências, WorkManager para sincronização, Retrofit/OkHttp para rede, Kotlin Serialization, Hilt e Coil. Manter a leitura local no caminho de abertura e carregar imagens sob demanda. Medir memória e conexões em modelos de entrada antes de ampliar os limites.

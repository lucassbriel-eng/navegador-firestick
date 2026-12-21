# Dados locais

A versão inicial mantém uma biblioteca por instalação em library-v1. Cada registro tem título, URL HTTPS, grupo e indicador de favorito. A chave de deduplicação é a URL completa, incluindo consulta. Uma nova URL assinada pode gerar outro item. O nome e grupo da entrada mais recente vencem quando a URL é idêntica.

O arquivo contém um vetor de inicialização de 12 bytes seguido pelo conteúdo JSON protegido por AES-GCM. A chave pertence ao Android Keystore. A gravação usa AtomicFile. O modelo só publica o novo estado depois de salvar. Em falha de leitura, impede nova importação até recuperação ou exclusão explícita.

## Próxima estrutura

Proposta para Room: Source, Channel, Stream, Favorite, Program, Media, Episode e Progress. Usar identificadores estáveis por origem, índices de canal e horário, e vínculo de favorito independente de URLs temporárias. Proteger dados particulares também na migração.

Para migrar, ler o formato antigo, validar contagem e favoritos, gravar em transação e reabrir antes de remover o original. Testar interrupção e falta de espaço. A recuperação entre instalações depende de um futuro backup protegido.

Na versão 0.2, o indicador opcional tuned identifica itens da busca local. Registros anteriores assumem falso e continuam manuais. Na troca de lote, a estação manual prevalece em colisões de endereço. Os favoritos da sintonia podem acompanhar o nome estável da estação na troca de URL.

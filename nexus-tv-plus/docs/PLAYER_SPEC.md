# Player interno

A seleção de uma estação abre uma instância do Media3 ExoPlayer ligada a PlayerView. A mídia de teste vem dos assets. As entradas do usuário apontam para HTTPS. Os módulos de HLS e DASH estão incluídos, além da reprodução progressiva. A seleção do formato depende do endereço e do conteúdo entregue. Validar MP4, HLS/M3U8, MPEG-TS e DASH em cada aparelho.

## Estados e comandos

1. **Preparando** mostra indicador de espera. O usuário pode sair durante o carregamento.
2. **Reproduzindo** usa os controles do PlayerView. A perda do primeiro plano pausa a reprodução.
3. **Falha** mantém o usuário na tela, com mensagem genérica e nova tentativa manual.
4. **Voltar** descarta a instância, remove observadores e retorna à interface.

## Evolução

Testar decodificação por hardware de SD a 4K, qualidade adaptativa, seleção de áudio, legendas internas e externas, buffer por classe de memória e zapping. Planejar miniplayer, retomada de VOD e preservação de posição ao girar o aparelho. Para troca automática, escolher só alternativas equivalentes da mesma origem autorizada, conforme a [política de fontes](SOURCE_POLICY.md).

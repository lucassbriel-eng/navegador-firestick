# Navegador Voz 2.3 beta
[Downloads para Fire TV](Fire-TV/). Aplicativo de teste separado da edição 2.2.2. Usa WebView do sistema.

Pressione Menu para acessar a busca, favoritas em três pastas, abas leves, leitura de texto, privacidade e ajuste do cursor ou zoom. Segure Menu para gestão do cache. Para trocar um atalho, abra a página e escolha Editar atalhos. A busca fica fixa. Os outros sete atalhos podem ser restaurados. As cinco abas guardam o endereço em memória, recarregam ao alternar e não preservam formulários. O histórico opcional grava até 40 endereços sem parâmetros ou fragmentos. Favoritos e atalhos podem incluir dados de sessão, use páginas públicas.

A sessão privada depende de um WebView com múltiplos perfis, solicita a exclusão do perfil ao fechar e desativa downloads. Não oculta o IP. Sem suporte o app cancela a sessão. Cookies de terceiros desligados inicialmente. Ações de mídia atuam no player HTML5 detectado enquanto o app está em primeiro plano. O envio de busca por voz depende da Amazon.

Build com JDK 17, Gradle 8.9 e Android SDK 35. Dentro de navegador-2.1 use gradle assembleDebug. As listas e o script originais vêm do ZIP da raiz. O workflow compara os arquivos com o APK e testa em emulador Android 11. Teste com controle real e Alexa ainda necessário.

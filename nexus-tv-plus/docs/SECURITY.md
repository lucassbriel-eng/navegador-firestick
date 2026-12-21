# Segurança da primeira versão

A biblioteca usa uma chave AES do Android Keystore e GCM com vetor gerado a cada gravação. O arquivo fica no diretório privado sem backup. O manifesto desativa backup e tráfego em texto claro. A janela solicita proteção contra captura de tela. O campo de importação mascara a entrada. O aplicativo não envia credenciais a um serviço próprio.

O importador limita tamanho, quantidade de itens e comprimento das URLs. Ele exige esquema https, host válido e ausência de usuário e senha no campo de autoridade da URL. As URLs podem conter parâmetros sensíveis e não devem ser registradas. Só abrir arquivos escolhidos pelo usuário.

## Revisão antes de distribuir

- Conferir logs de sistema e bibliotecas, redirecionamentos, nomes de itens e mensagens de falha com dados sintéticos.
- Definir política para endereços locais e redirecionamentos de mídia antes de criar verificações automáticas.
- Testar perda da chave, arquivo corrompido e restauração após interrupção. Implementar PIN parental e exportação protegida antes de oferecer essas funções.
- Manter chaves de lançamento fora do código. Separar assinatura de APK e assinatura do catálogo. Revisar dependências e limitar permissões dos fluxos.

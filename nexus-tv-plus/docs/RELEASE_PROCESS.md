# Compilação e distribuição

O projeto usa o identificador provisório br.com.tvaberta.familia e a versão 0.5.0-dev. O artefato de depuração serve para testes. O processo ainda não produz uma versão de loja.

1. Conferir o commit e a execução **TV Aberta Android** no GitHub Actions. O fluxo **APK** da raiz compila o navegador.
2. Após sucesso, abrir **Artifacts**, baixar **tv-aberta-debug** e extrair app-debug.apk.
3. Para um dispositivo de desenvolvimento já autorizado, usar `adb install -r app-debug.apk` no diretório extraído. Verificar compatibilidade da assinatura com qualquer instalação anterior antes de atualizar. Não remover uma instalação com dados importantes sem cópia protegida.
4. Seguir o [roteiro de testes](TEST_PLAN.md) e registrar os resultados por modelo.

## Antes de um lançamento

Definir identificador definitivo, versionamento, custódia da chave de assinatura, canal de distribuição e política de atualização. Validar o APK, assinatura e migração dos dados sobre a versão anterior. Gerar notas, manual de instalação e guia de uso. Uma instalação pode exigir confirmação do sistema.

Os builds de depuração criados em ambientes diferentes podem usar chaves distintas. Uma falha de atualização por assinatura requer uma compilação compatível. Para uma regressão de produção, interromper a distribuição e preparar versão corretiva com código de versão superior e migração validada.

Para esta versão, uma execução na main com o marcador de publicação do TV Aberta gera a prévia tv-aberta-v0.5.0 com APK de depuração e SHA256SUMS.txt. A prévia fica separada do lançamento do navegador.

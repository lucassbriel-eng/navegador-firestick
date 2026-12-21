# NEXUS TV+

Aplicativo Android em desenvolvimento para TV aberta pela internet e reprodução de listas particulares. A versão 0.2.0-dev traz TV Cultura, Rede Minas e Band Minas em seus players oficiais. O aparelho precisa de conexão e WebView compatível. O aplicativo não controla uma antena ou sintonizador físico.

O projeto está isolado nesta pasta. O ZIP e a compilação do navegador pertencem a outro aplicativo.

## Primeiro uso

1. Em **TV aberta**, selecione uma emissora. Se necessário, mova o ponteiro com as setas e pressione OK sobre o botão de reprodução. Para rolar, leve o ponteiro ao limite da tela. Em celulares, toque diretamente no player. Use Voltar para sair.
2. Para ampliar a seleção, use **Buscar canais no GitHub → Iniciar busca**. A verificação exibe uma prévia sem som. Aguarde o término ou salve os encontrados. Em **Sintonia local**, selecione a emissora para assistir com áudio. A quantidade varia conforme a rede e o momento. O teste de imagem e som no fim da tela funciona offline.
3. Abra **Importar** e escolha um arquivo M3U em UTF-8, cole o texto da lista ou informe um endereço HTTPS direto de mídia. Se a TV não oferecer um seletor de arquivos, use o campo de texto.
4. Em **Minha lista**, procure o nome ou grupo e selecione o item. Use ☆ para marcar e ★ para desmarcar. Abra **Favoritos** para ver a seleção.
5. Para remover o conteúdo local, entre em **Importar → Apagar lista e favoritos** e confirme.

As listas são mescladas pelo endereço completo. O limite é de 1 MiB por entrada e 2.000 itens no total. Um link para uma lista remota não é baixado pelo importador. Para HLS, informe o endereço do manifesto de reprodução. Não cole credenciais no repositório nem em relatos de falha.

A sintonia opcional consulta uma revisão fixa do índice comunitário iptv-org. Sinais de terceiros ficam no dispositivo. O aplicativo não distribui listas particulares. Veja a [política de fontes](docs/SOURCE_POLICY.md).

## Compilar

Use JDK 17, Gradle 8.9 instalado, Android SDK 35 e Build Tools 35.0.0. No Android Studio, abra esta pasta como projeto independente. Para a linha de comando, configure ANDROID_HOME e execute a partir da raiz do repositório:

```sh
cd nexus-tv-plus
gradle testDebugUnitTest assembleDebug
```

O APK de desenvolvimento fica em `app/build/outputs/apk/debug/app-debug.apk`. O [fluxo NEXUS TV+ Android](../.github/workflows/nexus-tv-plus.yml) também gera o artefato `nexus-tv-plus-debug` após sucesso. O fluxo APK da raiz continua dedicado ao navegador.

## Documentação

| Tema | Documentos |
| --- | --- |
| Produto | [Projeto mestre](docs/MASTER_PROJECT.md) · [Requisitos](docs/REQUIREMENTS.md) · [Etapas](docs/ROADMAP.md) |
| Implementação | [Arquitetura](docs/ARCHITECTURE.md) · [Interface](docs/DESIGN_SYSTEM.md) · [Dados](docs/DATABASE.md) |
| Reprodução | [Player](docs/PLAYER_SPEC.md) · [Catálogo](docs/CATALOG_SPEC.md) · [Fontes](docs/SOURCE_POLICY.md) |
| Proteção | [Segurança](docs/SECURITY.md) · [Privacidade](docs/PRIVACY.md) · [Erros](docs/ERROR_HANDLING.md) |
| Qualidade | [Testes](docs/TEST_PLAN.md) · [Compatibilidade](docs/COMPATIBILITY.md) · [Distribuição](docs/RELEASE_PROCESS.md) |
| Contribuição | [Instruções do projeto](AGENTS.md) |

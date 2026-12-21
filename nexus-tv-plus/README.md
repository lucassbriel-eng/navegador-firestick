# NEXUS TV+

Aplicativo Android em desenvolvimento para assistir a vídeos e canais com o player interno. A versão 0.1.0-dev permite testar a reprodução sem internet, adicionar fontes particulares, buscar por nome ou grupo e marcar favoritos.

O projeto está isolado nesta pasta. O ZIP e a compilação do navegador pertencem a outro aplicativo.

## Primeiro uso

1. Abra **Início → Reproduzir teste**. O clipe de 12 segundos mostra uma barra em movimento e emite pulsos sonoros. Volte para encerrar.
2. Abra **Importar** e escolha um arquivo M3U em UTF-8, cole o texto da lista ou informe um endereço HTTPS direto de mídia. Se a TV não oferecer um seletor de arquivos, use o campo de texto.
3. Em **Minha lista**, procure o nome ou grupo e selecione o item. Use ☆ para marcar e ★ para desmarcar. Abra **Favoritos** para ver a seleção.
4. Para remover o conteúdo local, entre em **Importar → Apagar lista e favoritos** e confirme.

As listas são mescladas pelo endereço completo. O limite é de 1 MiB por entrada e 2.000 itens no total. Um link para uma lista remota não é baixado pelo importador. Para HLS, informe o endereço do manifesto de reprodução. Não cole credenciais no repositório nem em relatos de falha.

**O catálogo oficial está vazio.** Nenhuma emissora vem configurada. Veja a [política de fontes](docs/SOURCE_POLICY.md).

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

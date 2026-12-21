# TV Aberta

Versão Android de teste 0.4.0-dev para reprodução pela internet. O guia numera os canais encontrados, as importações manuais e os players oficiais em uma lista. Os canais sintonizados têm preferência. O navegador do repositório continua em seu projeto original.

## Instalação e sintonia

O pacote br.com.tvaberta.guia instala ao lado das versões anteriores. As bibliotecas são independentes. Para usar arquivos antigos na edição TV Aberta, importe as listas novamente. Os dados do app anterior não são migrados.

1. Com **Sintonizar canais** em destaque, pressione OK e confirme a busca. O aparelho testa Globo, SBT e Record em rodadas e salva o primeiro sinal com vídeo de cada rede. Se houver resultado, a busca rápida substitui os sinais anteriores dessas três redes e mantém as demais emissoras. Se nenhum sinal for encontrado, a biblioteca é preservada.
   Os atalhos **Buscar Globo**, **Buscar SBT** e **Buscar Record** aparecem para redes ainda sem sinal salvo. É possível testar uma rede por vez.
2. Para procurar também afiliadas e outras redes abertas, entre em **Listas → Sintonizar toda a TV aberta**. A busca completa substitui a sintonia anterior quando produz resultados. Salvar parcialmente também substitui esse lote. As entradas manuais são preservadas.
3. Para usar um arquivo próprio, abra **Listas**. Escolha um M3U em UTF-8 ou cole o conteúdo ou endereço HTTPS direto. O limite é de 1 MiB por importação e 2.000 itens. Um manifesto HLS requer o endereço de mídia.
4. Para verificar a reprodução offline, use **Listas → Teste local de imagem e som**.

## Controle remoto e toque

| Contexto | Comando |
| --- | --- |
| Guia | Setas verticais para navegar, OK para prévia e outro OK para tela cheia. MENU abre a busca. Direita na emissora alterna a estrela. Esquerda volta ao menu superior. |
| Menu superior | Esquerda e direita selecionam uma aba. Pressione OK e desça até a lista. |
| Tela cheia | Para cima ou CH+ avança. Para baixo ou CH− retorna. Os números selecionam um canal após uma breve pausa. OK abre o guia. |
| Player web | Menu ou Play/Pause alterna o cursor. Use as setas e OK para acionar o player do site. Voltar encerra o cursor. |
| Celular | Toque na emissora para a prévia e no vídeo para ampliar. No vídeo nativo, deslize verticalmente para trocar ou toque para revelar os comandos. |

Com pelo menos dois sinais nativos, as setas percorrem esses sinais sem abrir sites durante a troca. Os demais canais continuam disponíveis no guia. Em Favoritos, a troca percorre a seleção.

A busca consulta três índices do GitHub sob confirmação. O resultado depende da conexão, do provedor e dos codecs. A seleção automática exclui emissoras dedicadas a religião e política. Não filtra programas individuais. A disponibilidade de cada canal é verificada no aparelho. Veja a [política de fontes](docs/SOURCE_POLICY.md).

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

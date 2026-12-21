# TV Aberta

Esta edição Android 0.5.0 abre diretamente no guia. O pacote de teste br.com.tvaberta.familia aparece como **TV Aberta 5** para que a versão anterior e seus dados possam continuar no aparelho. As instalações são independentes.

## Assistir

Abra o app com internet. O primeiro uso busca sinais sem precisar de configuração. A lista aparece aos poucos. A TV Cultura tem um player oficial de reserva. Se o sinal direto estiver disponível, o guia dá prioridade a ele.

| Ação | Controle remoto | Celular |
| --- | --- | --- |
| Ver outra emissora | Suba ou desça pela lista | Toque no canal |
| Ampliar | OK | Toque na imagem |
| Voltar ao guia | OK ou Voltar | Voltar ou Guia |
| Trocar em tela cheia | Setas verticais, CH+/CH− ou número | Deslize para cima ou para baixo no vídeo nativo |
| Favoritar | Seta direita na emissora | Toque na estrela |
| Abrir categorias | Seta esquerda e depois setas laterais e OK | Toque na aba |
| Localizar um canal | Menu no guia | Toque na lupa |

A edição usa TV pela internet. Não requer antena física. A seleção automática exclui emissoras dedicadas a religião ou política, Band Minas e Rede Minas. Não filtra programas individuais. Os canais disponíveis dependem dos sinais e da conexão.

## Atualização

A cada seis horas o app verifica a lista enquanto está aberto. Se estava fechado, a verificação vencida acontece no próximo uso. A busca tem prioridade para Globo, SBT e Record. A primeira reprodução pode levar algum tempo. Sem resultados, a biblioteca anterior permanece disponível e o app tenta de novo. A seleção e a validação de mídia são locais. Veja a [política de fontes](docs/SOURCE_POLICY.md).

Em **Ajustes** é possível desligar a atualização, pedir uma nova verificação, reproduzir o clipe local de teste ou importar um M3U particular. Os dados particulares não são publicados. A importação aceita até 1 MiB de texto ou 2.000 itens HTTPS. A TV Cultura pode exigir interação no player oficial. Em tela cheia, Menu ou Play/Pause alterna o cursor desse player.

## Compilar

Use JDK 17, Gradle 8.9 instalado, Android SDK 35 e Build Tools 35.0.0. No Android Studio, abra esta pasta como projeto independente. Para a linha de comando, configure ANDROID_HOME e execute a partir da raiz do repositório:

```sh
cd nexus-tv-plus
gradle testDebugUnitTest assembleDebug
```

O APK de desenvolvimento fica em `app/build/outputs/apk/debug/app-debug.apk`. O [fluxo TV Aberta Android](../.github/workflows/nexus-tv-plus.yml) também gera o artefato `tv-aberta-debug` após sucesso. O fluxo APK da raiz continua dedicado ao navegador.

## Documentação

| Tema | Documentos |
| --- | --- |
| Produto | [Projeto mestre](docs/MASTER_PROJECT.md) · [Requisitos](docs/REQUIREMENTS.md) · [Etapas](docs/ROADMAP.md) |
| Implementação | [Arquitetura](docs/ARCHITECTURE.md) · [Interface](docs/DESIGN_SYSTEM.md) · [Dados](docs/DATABASE.md) |
| Reprodução | [Player](docs/PLAYER_SPEC.md) · [Catálogo](docs/CATALOG_SPEC.md) · [Fontes](docs/SOURCE_POLICY.md) |
| Proteção | [Segurança](docs/SECURITY.md) · [Privacidade](docs/PRIVACY.md) · [Erros](docs/ERROR_HANDLING.md) |
| Qualidade | [Testes](docs/TEST_PLAN.md) · [Compatibilidade](docs/COMPATIBILITY.md) · [Distribuição](docs/RELEASE_PROCESS.md) |
| Contribuição | [Instruções do projeto](AGENTS.md) |

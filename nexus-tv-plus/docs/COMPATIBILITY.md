# Compatibilidade

O módulo foi configurado com minSdk 23, compileSdk 35 e targetSdk 35. O manifesto declara entrada para launcher Android e Leanback, sem obrigatoriedade de tela sensível ao toque. Estes valores são escolhas iniciais de desenvolvimento.

| Alvo | Verificação necessária |
| --- | --- |
| Fire TV Stick baseado em Android | Confirmar modelo, geração, versão do Fire OS, nível de API, memória, teclado, seletor de arquivo e controle. |
| Android TV e Google TV | Verificar banner, abertura pelo launcher, D-pad, Voltar e comandos de mídia. |
| Celular e tablet Android | Testar orientação, barras do sistema, tamanho da fonte, teclado e seletor de documentos. |

Aparelhos sem suporte à instalação de APK Android ficam fora desta entrega. Reproduzir mídia de teste própria em SD, HD, Full HD e 4K para avaliar codec, áudio, legendas, consumo e estabilidade em cada alvo. Ainda não há homologação em dispositivo físico.

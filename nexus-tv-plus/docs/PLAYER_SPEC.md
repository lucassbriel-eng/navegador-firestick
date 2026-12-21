# Player ao vivo

LiveSurface usa uma instância do Media3 ExoPlayer com TextureView. O guia e a tela cheia compartilham essa mesma superfície. Trocas rápidas entre itens nativos cancelam a preparação intermediária com intervalo de 125 ms. O tempo até a imagem depende do manifesto, buffer e conexão. O player pausa em segundo plano e é liberado ao deixar a tela de TV.

A seta para cima avança e a seta para baixo retorna. Use OK em tela cheia para abrir o guia, OK na lista para mudar a prévia e OK novamente para ampliar e os números para selecionar diretamente. Durante a navegação, o canal em reprodução permanece na prévia. No celular, arraste verticalmente para mudar de canal. Em uma falha, escolha outro canal ou selecione o mesmo no guia para tentar novamente.

Os serviços web preservam os players de origem. Menu ou Play/Pause ativa o cursor no controle remoto, e Voltar sai do cursor. Ações no player da emissora podem ser necessárias. O vídeo local de diagnóstico mantém o PlayerView com os controles padrão. Qualidade real, legendas e codecs ainda exigem testes por aparelho.

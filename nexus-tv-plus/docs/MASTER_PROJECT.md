# NEXUS TV+ · Projeto mestre

O objetivo é reunir TV aberta, listas particulares, filmes, séries, guia, clima e notícias em uma experiência em português brasileiro. As plataformas pretendidas são Fire TV Stick com sistema baseado em Android, Android TV, Google TV, celulares e tablets Android. A interface deve funcionar com controle remoto ou toque, sem cadastro obrigatório, publicidade ou mensalidade própria.

Esta edição de engenharia consolida o documento original e as decisões recuperadas do planejamento 2.0. A referência para o estado do código é a [matriz de requisitos](REQUIREMENTS.md).

## Primeira entrega

O app abre sem conta, reproduz um clipe original de diagnóstico e mantém uma biblioteca local de endereços HTTPS, grupos e favoritos. A lista pode ser importada sem publicar seus dados. As fontes particulares permanecem separadas do futuro catálogo oficial. A tela TV aberta reúne três players oficiais e uma busca local opcional. Falta homologação por modelo de aparelho.

## Experiência planejada

- **Início e TV ao vivo** com destaque, favoritos, último canal opcional, troca rápida, qualidade adaptativa e diagnóstico de indisponibilidade.
- **Biblioteca** com filmes e séries das fontes do usuário, categorias, temporadas, episódios, histórico, retomada e próximo episódio. Avaliar metadados, capas, sinopses, elenco, ano, gêneros, classificação e trailers via TMDB.
- **Guia** com XMLTV, associação de canais, programação atual e futura, progresso e lembretes.
- **Listas** com M3U, M3U8, Xtream Codes, servidores compatíveis, QR, testes, reparo, atualização incremental e backup protegido.
- **Ambiente** com relógio de Brasília em 24 horas, data e clima de Augusto de Lima – MG como padrão editável. Previsão de sete dias, Celsius, sensação térmica, chuva, umidade, vento e alertas quando disponíveis. Avaliar Open-Meteo.
- **Notícias** por RSS ou API autorizada com veículo, data, categorias, destaques e deduplicação. Avaliar Agência Brasil, BBC News Brasil, G1 e Agência Minas. Proteger a tela com variação de posição, brilho noturno, tempo configurável e saída imediata pelo controle.
- **Ajustes e diagnóstico** com cache, última versão válida, sincronização, reconexão, PIN, estado de cada serviço, reparo e exportação de registros sanitizados.

## Critérios do produto

Reprodução interna sem redirecionamento, dados locais disponíveis no início, favoritos preservados em falhas e atualizações, catálogo atualizável sem reinstalação e isolamento de falhas por serviço. A assinatura de distribuição, o serviço remoto e a disponibilidade de conteúdo são decisões em aberto. Consulte o [roteiro](ROADMAP.md).

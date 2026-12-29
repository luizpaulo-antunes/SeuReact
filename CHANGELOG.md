# Changelog

Todas as mudanças relevantes deste projeto são documentadas aqui. O projeto segue [Semantic Versioning](https://semver.org/lang/pt-BR/) e mantém uma seção `Não lançado` para o próximo ciclo.

## Não lançado

## 0.3.3-rc.4 - 2026-12-29

- O limitador do PiP do DualCam usa estado interno explícito antes do primeiro commit, evitando liberar todas as atualizações quando o relógio de teste começa em zero.

## 0.3.3-rc.3 - 2026-12-29

- O limitador do PiP do DualCam aplica a primeira posição sem esperar o intervalo mínimo, corrigindo teste unitário e um possível atraso na abertura do modo.

## 0.3.3-rc.2 - 2026-12-29

- Corrige a compilação do gesto do PiP no DualCam no CI (detector de transformação sem aninhar `awaitEachGesture`).

## 0.3.3-rc.1 - 2026-12-29

- O DualCam limita atualizações do PiP durante arraste e pinça para reduzir travamentos, aplica o último enquadramento ao soltar o dedo, usa prévia em até 720p enquanto mantém a gravação em HD e isola o cronômetro da recomposição da tela da câmera.

## 0.3.2 - 2026-12-24

- Na pós-edição, arraste títulos com um dedo e use pinça ou rotação com dois dedos sobre ou ao redor do texto, inclusive nas margens da prévia vertical.
- A posição, o tamanho e a rotação ficam salvos no rascunho e aparecem no MP4. Os gestos foram confirmados em aparelho físico.

## 0.3.2-rc.2 - 2026-12-24

- A pinça e a rotação do título funcionam quando os dedos começam ao redor do texto ou nas margens laterais da prévia vertical.

## 0.3.2-rc.1 - 2026-12-24

- Na pós-edição, arraste o título com um dedo e use dois dedos para mudar o tamanho e girá-lo na prévia. A posição, a escala e a rotação ficam salvas no projeto e são aplicadas ao MP4.

## 0.3.1 - 2026-12-19

- Títulos e adesivos ficam na pós-produção e podem ser arrastados diretamente na prévia.
- Toques para destacar pontos no vídeo funcionam durante a gravação em todos os layouts e aparecem na exportação.

## 0.3.0 - 2026-12-19

- O estúdio de React ganhou dois layouts com câmera em cima e vídeo embaixo. **Meio a meio** divide o quadro igualmente e **Câmera em 1/3** reserva dois terços para o vídeo. A timeline registra as trocas de layout durante a gravação.
- Na preparação e na pós-edição, **Títulos e adesivos** permite combinar três estilos de título, quatro fontes locais e seis adesivos. Cada elemento tem posição e tamanho próprios, fica salvo no rascunho e aparece durante todo o MP4.
- Gravação, troca de layout com o vídeo pausado e comparação da prévia com o MP4 exportado foram validadas em aparelho físico.

## 0.3.0-rc.18 - 2026-12-14

- O teleprompter começa desativado. Mostrar ou ocultar o roteiro salva a escolha para as próximas gravações de React e DualCam.
- “Criar novo react” aceita um ou vários vídeos. Para seleções múltiplas, o estúdio prepara uma sequência local com a proporção do primeiro vídeo e mostra o progresso. Pausa, navegação, pós-edição e exportação usam essa mesma sequência.

## 0.3.0-rc.17 - 2026-12-14

- Na pós-edição do React, o cursor acompanha a reprodução real da câmera e do microfone. Cortes usam a playlist do player e o vídeo original é reposicionado ao navegar ou quando sua posição muda na gravação.
- Durante uma pausa do vídeo original, o rosto continua em movimento na prévia. Uma troca de layout no mesmo quadro pausado preserva esse quadro.

## 0.3.0-rc.16 - 2026-12-14

- Novos projetos de React usam 1080p como qualidade padrão de exportação. A opção 720p continua disponível. Projetos existentes conservam a qualidade salva.
- A prévia da câmera do React passa a priorizar 1920 × 1080 em 16:9, com seleção de resolução compatível pelo CameraX.

## 0.3.0-rc.15 - 2026-12-14

- No React, “Ampliar câmera” coloca o rosto em tela cheia e o vídeo em miniatura em qualquer proporção. “Ampliar vídeo” restaura a disposição anterior. O vídeo pode continuar pausado durante as duas trocas.
- A seleção de câmera frontal ou traseira durante a gravação fica em “Destaques e ajustes”.

## 0.3.0-rc.14 - 2026-12-03

- Corrigida a exportação de legendas para limpar o bitmap reutilizado a cada frame, impedindo que uma legenda anterior permaneça ou seja desenhada por cima da seguinte.
- Adicionado teste instrumentado que verifica a troca de legendas e a limpeza do frame quando não há legenda ativa.

## 0.3.0-rc.13 - 2026-11-30

### Adicionado

- Teleprompter compartilhado entre React horizontal, React Reels e DualCam, com editor para colar o roteiro, velocidades lenta, média e rápida, pausa, retomada, reinício e rolagem manual.
- O roteiro e a velocidade ficam salvos localmente para sobreviver à troca de modo e à reabertura do aplicativo; o texto continua sendo apenas um apoio de tela e não aparece no MP4.

### Melhorado

- Reações horizontais ganharam um botão independente para alternar, durante a gravação, entre vídeo em tela cheia com câmera menor e câmera em tela cheia com vídeo menor.
- A troca preserva a posição exata do vídeo-fonte, a continuidade do áudio e a timeline, e agora é reproduzida da mesma forma na prévia do editor e na exportação.
- O teleprompter inicia do topo quando a gravação é confirmada, mantém a posição ao pausar ou ocultar e retoma automaticamente após uma edição feita enquanto rolava.

### Qualidade

- Motor de rolagem puro, monotônico e independente da taxa de quadros, sem atualizar o estado global da câmera a cada frame.
- Oitenta e sete testes unitários aprovados, incluindo cadência, pausa, velocidade, fim do roteiro, persistência do evento de layout e composição das duas disposições.
- Android Lint, APK debug e APK de testes instrumentados compilados localmente.

### Validação pendente

- Confirmar em aparelho físico que o teleprompter permanece acima das prévias nas três telas, não aparece no MP4 e continua legível com texto longo e escala de fonte ampliada.
- Gravar e exportar uma reação horizontal alternando as camadas durante play e pause para comparar prévia, timeline, áudio e arquivo final.

## 0.3.0-rc.12 - 2026-11-30

### Corrigido

- A transcrição deixou de retornar somente palavras isoladas em vídeos com fala brasileira, ruído ambiente ou áudio misturado da reação.
- Vídeos longos são processados em blocos de contexto, impedindo que o reconhecimento incompleto de um trecho descarte o restante da gravação.

### Melhorado

- O antigo Vosk pequeno foi substituído pelo Whisper `base` multilíngue quantizado em INT8, executado localmente pelo sherpa-onnx e fixado explicitamente no idioma português.
- Os blocos procuram uma região de menor energia para não cortar a fala no meio; todas as palavras reconhecidas são alinhadas às regiões audíveis e agrupadas nos modelos de legenda já existentes.
- O runtime inclui somente bibliotecas ARM64 e os arquivos quantizados necessários ao Redmi 15C, sem enviar áudio ou depender da internet.

### Qualidade

- Runtime e modelo oficiais são verificados por SHA-256 durante o build.
- Testes cobrem a escolha de silêncio entre blocos, a preservação de todas as palavras, o alinhamento temporal por atividade de áudio e a conversão de 48 kHz para 16 kHz.

## 0.3.0-rc.11 - 2026-11-29

### Corrigido

- A geração de legendas deixou de depender do `SpeechRecognizer` do Android, que recusava áudio pré-gravado com `ERROR_NETWORK` no Redmi 15C mesmo com conexão ativa.
- O áudio decodificado agora é convertido para PCM mono de 16 bits a 16 kHz antes da transcrição, evitando diferença de canais, encoding ou taxa de amostragem entre codecs.

### Melhorado

- O app inclui o motor Vosk e o modelo brasileiro `vosk-model-small-pt-0.3`, executando a transcrição e os timestamps de cada palavra inteiramente no aparelho.
- A normalização é feita em fluxo, sem carregar a faixa de áudio completa na memória, e combina os canais antes de reduzir a taxa de amostragem.
- As permissões `INTERNET`, `ACCESS_NETWORK_STATE` e a consulta ao serviço de voz foram removidas do manifesto do app.

### Qualidade

- O modelo oficial é verificado por SHA-256 durante o build e empacotado no APK junto às bibliotecas nativas ARM64 usadas pelo Redmi 15C.
- Testes cobrem o parser dos resultados Vosk, os timestamps e a conversão de 48 kHz para 16 kHz; a suíte mantém 70 testes sem falhas.

## 0.3.0-rc.10 - 2026-11-29

### Corrigido

- O aplicativo agora declara as permissões normais `INTERNET` e `ACCESS_NETWORK_STATE`, necessárias para o serviço de reconhecimento de voz online gerar legendas.
- Falhas `ERROR_NETWORK` deixaram de afirmar que o aparelho está sem internet e agora descrevem corretamente que o serviço de transcrição não conseguiu usar a conexão.

### Melhorado

- Erros transitórios de rede, timeout, servidor desconectado ou reconhecedor ocupado recebem uma segunda tentativa automática antes de interromper a geração.
- Mensagens diferentes identificam falhas de rede, servidor, idioma, excesso de tentativas, áudio e incompatibilidade do serviço de voz.

### Qualidade

- O manifest empacotado foi verificado com as duas permissões de conectividade.
- Testes cobrem a classificação de falhas transitórias e impedem que indisponibilidade do idioma seja reportada como problema de internet.

## 0.3.0-rc.9 - 2026-11-29

### Corrigido

- A prévia da pós-edição do DualCam agora usa a posição real do ExoPlayer como relógio, sem avançar artificialmente enquanto o decoder está em `BUFFERING`.
- O editor deixou de disparar `seek` repetidamente durante o play, removendo o ciclo de carregamento e reposicionamento que fazia a imagem travar mesmo com o MP4 final perfeito.
- Divisões e exclusões do DualCam são reproduzidas como uma playlist nativa de trechos recortados pelo Media3, mantendo o cursor alinhado à timeline editada.

### Desempenho

- A interface observa o player a cada 100 ms em vez de reconstruir o estado a cada 50 ms, reduzindo pela metade o trabalho de composição durante a prévia.
- O cálculo da posição compactada entre trechos não cria coleções temporárias durante a reprodução.

### Qualidade

- Testes cobrem a conversão da posição interna da playlist para a timeline após cortes e rejeitam índices de trecho inválidos.

## 0.3.0-rc.8 - 2026-11-29

### Corrigido

- O shader que preserva o rosto no círculo do DualCam caiu de duas amostragens da imagem inteira para uma única amostragem por pixel, removendo o principal gargalo de GPU da gravação.
- Preview e `VideoCapture` agora solicitam a mesma cadência estável de 30 fps, compatível com as câmeras do Redmi 15C, evitando alternância de frame rate entre os dois destinos.
- Finalizar um DualCam sem cortes nem legendas reutiliza o MP4 original do CameraX, sem recodificar ou alterar seus timestamps.

### Desempenho

- A correção de geometria é recalculada apenas quando a janela menor muda, e não mais a cada frame.
- Os uniforms OpenGL reutilizam buffers fixos e deixaram de criar arrays durante a gravação.
- A prévia usa `SurfaceView` quando o aparelho permite, reduzindo latência e uma composição extra de GPU em relação ao `TextureView`.
- O arquivo bruto do DualCam permanece preservado para exportação direta e como fallback não destrutivo da pós-edição.

### Qualidade

- Testes cobrem o reaproveitamento do vídeo intacto e impedem esse atalho quando existem cortes, legendas ou composição de reação.
- Ajustes calibrados para o perfil do Redmi 15C: Helio G81-Ultra, Mali-G52 MC2 e captura 720p/1080p limitada a 30 fps.

## 0.3.0-rc.7 - 2026-11-29

### Corrigido

- O recorte circular do DualCam agora usa a orientação lógica `9:16`, sem inverter o eixo de crop quando o CameraX entrega uma textura intermediária horizontal.
- A câmera menor preserva as proporções do rosto na prévia e no MP4, inclusive após mover, redimensionar ou trocar as lentes.
- Finalizar uma gravação DualCam abre diretamente a pós-edição em vez de encerrar no cartão de vídeo salvo.

### Melhorado

- Toque, Seta e Clique deixaram de usar imagens estáticas e agora são desenhados quadro a quadro em Canvas com glow, trajetória, pressão, ondas e partículas.
- Preview e MP4 compartilham o mesmo pintor vetorial e a mesma curva temporal, evitando diferença entre o efeito visto durante a gravação e o vídeo exportado.
- Gravações DualCam entram no editor como uma faixa composta, com timeline, divisão, exclusão de trechos e geração de legendas pelo áudio do próprio vídeo.

### Qualidade

- A geometria do crop não depende mais das dimensões do buffer OpenGL intermediário.
- Exportador aceita projetos compostos de faixa única sem adicionar uma segunda câmera sobre o DualCam já pronto.

## 0.3.0-rc.6 - 2026-11-29

### Adicionado

- Estúdio de pós-edição aberto automaticamente ao finalizar uma gravação, antes de qualquer exportação.
- Preview sincronizado do vídeo original e da câmera, com reprodução, scrub e duração final editada.
- Timeline não destrutiva com miniaturas, seleção de trechos, divisão no cursor e exclusão de cortes.
- Geração, ativação, estilo e revisão das legendas dentro do mesmo fluxo de edição.

### Melhorado

- Cortes agora compactam vídeo original, câmera, áudio, marcadores e legendas usando a mesma referência temporal.
- Projetos prontos ou com falha de exportação voltam ao editor sem perder os arquivos brutos ou os cortes salvos.

### Qualidade

- Banco atualizado para persistir os trechos editados e restaurar a timeline ao reabrir o projeto.
- Testes cobrem divisão, exclusão, compactação temporal, ajuste das legendas e persistência dos cortes.

## 0.3.0-rc.5 - 2026-11-29

### Adicionado

- Legendas automáticas em português a partir do áudio bruto do microfone em aparelhos com Android 14 ou mais recente.
- Tela de revisão para corrigir, adicionar ou excluir trechos antes de exportar o vídeo.
- Cinco modelos de legenda: Clean, Caixa, Karaokê, Impacto e Minimal.
- Controles de cor do texto, destaque, fundo, tamanho e posição vertical.
- Inclusão manual de legendas como alternativa quando o reconhecimento automático não está disponível.

### Melhorado

- Os marcadores Toque, Seta e Clique agora têm movimentos próprios de entrada, impacto e saída, com anéis de ênfase e explosão radial no clique.
- Preview e MP4 usam a mesma curva temporal, inclusive quando outros eventos dividem a timeline durante a animação.
- As legendas são aplicadas depois da composição de câmera e vídeo, permanecendo na posição correta em qualquer proporção de saída.

### Qualidade

- Migração preserva projetos existentes e adiciona armazenamento próprio para trechos e palavras sincronizadas.
- Testes cobrem agrupamento temporal, persistência das palavras e continuidade das animações.

## 0.3.0-rc.4 - 2026-11-29

### Corrigido

- A câmera circular menor do DualCam agora reutiliza a mesma geometria de crop central dos modos React e Reels, preservando as proporções do rosto sem esticar a imagem.
- A correção acompanha posição, tamanho e troca das câmeras e é aplicada tanto na prévia quanto no MP4 gravado.

### Qualidade

- Geometria de crop compartilhada entre React, Reels e DualCam para evitar divergências futuras.
- Testes unitários, Android Lint e APK debug validados localmente.

## 0.3.0-rc.3 - 2026-11-28

### Corrigido

- Os streams das câmeras frontal e traseira agora recebem o mesmo crop central em `9:16` antes da composição, evitando que buffers alternativos do modo concorrente sejam achatados dentro da janela menor.
- A prévia DualCam usa o mesmo preenchimento central da gravação para manter o enquadramento exibido e o MP4 alinhados.

### Qualidade

- Teste de regressão fixa a proporção do viewport no mesmo formato vertical do canvas de gravação.
- Release candidate destinada à nova validação física da câmera menor com ambas as lentes.

## 0.3.0-rc.2 - 2026-11-28

### Corrigido

- A janela menor do DualCam agora usa escala uniforme nos dois eixos, preservando a proporção da câmera sem achatar rostos ou objetos.
- A área de arraste e os limites da janela menor acompanham a geometria real exibida na prévia e gravada no MP4.

### Qualidade

- Teste de regressão garante que a composição Picture-in-Picture mantenha a mesma escala horizontal e vertical.
- Release candidate destinada à validação física do enquadramento da câmera menor em aparelhos com câmeras concorrentes.

## 0.3.0-rc.1 - 2026-11-26

### Adicionado

- Modo DualCam independente, com câmera traseira em tela cheia e frontal circular gravadas simultaneamente no mesmo MP4.
- Janela menor do DualCam arrastável e redimensionável, com troca ao vivo entre a câmera principal e a câmera em destaque.
- Salvamento direto da gravação DualCam em `Filmes/SeuReact`, seguido por confirmação e ação para assistir ao resultado.
- Troca entre câmera frontal e traseira durante a gravação, preservando um único arquivo de câmera e áudio contínuo.
- Estúdio automático em paisagem para fontes e saídas horizontais, com controles em painel lateral.
- Canvas de preparação na proporção real da saída, mantendo a câmera arrastável e redimensionável nos formatos circular, quadrado e arredondado.

### Interface

- Nova entrada `Gravar com DualCam` na Home, com fluxo próprio de permissão, preparação, gravação, finalização e resultado.
- Estados dedicados para aparelho incompatível, permissão negada, preparação, gravação, salvamento e erro recuperável.

### Corrigido

- Espelhamento da câmera agora acompanha cada troca de lente na timeline e no MP4 exportado.
- Posição e tamanho do overlay no preview agora correspondem ao resultado exportado, inclusive em `16:9`.
- Orientação fica travada durante gravação e finalização para evitar interrupção por rotação do aparelho.

### Validação pendente

- Validar em aparelho físico a composição concorrente, espelhamento, troca principal/PiP e o MP4 salvo pelo CameraX 1.7.
- Executar a matriz completa de validação de reações horizontais em aparelhos físicos.
- Refinar sincronização por modelo de aparelho e codecs HDR.

### Qualidade

- Quarenta e cinco testes unitários aprovados, incluindo geometria do DualCam, orientação e troca de lente na timeline.
- Android Lint aprovado sem erros ou avisos.
- APK debug e APK de testes instrumentados compilados localmente.

## 0.2.2-rc.5 - 2026-11-07

### Interface

- Home redesenhada como uma galeria responsiva, com cards visuais em duas colunas, duração, orientação e estado de cada projeto.
- Novo destaque para retomar projetos incompletos, falhos ou prontos para exportar sem procurar na galeria.
- Ação `Criar novo react` ganhou hierarquia principal e orientação sobre o uso de fones integrada ao cabeçalho.
- Estúdio recebeu cabeçalho compacto com nome do vídeo e indicador `REC` mais legível.
- Preparação e exportação foram reorganizadas em superfícies claras, com estados, progresso e próximas ações visualmente separados.
- Paleta, tipografia, cantos e espaçamentos foram unificados em um tema Material 3 próprio do SeuReact.

### Escopo

- Esta candidata altera apenas a apresentação em Jetpack Compose; captura, timeline, composição, áudio e exportação permanecem idênticos à `rc.4`.

### Qualidade

- Trinta e nove testes unitários aprovados.
- Android Lint, APK debug e APK de testes instrumentados validados localmente.

## 0.2.2-rc.4 - 2026-11-07

### Corrigido

- O vídeo original agora é escalado dos pixels nativos para preencher a saída mantendo sua proporção, eliminando a miniatura central cercada por preto.
- A câmera volta a permanecer visualmente vinculada ao vídeo, preservando posição e tamanho relativos no preview e no MP4.

### Interface

- Painel de gravação reduzido para manter o vídeo como elemento principal da tela.
- Timeline, play/pause, saltos, mute, descarte e finalização permanecem sempre visíveis.
- Marcadores, zoom e volume ficam recolhidos em `Destaques e ajustes` e só ocupam espaço quando solicitados.
- As opções de marcador agora são `Toque`, `Seta` e `Clique`.
- `Clique` usa um alvo pulsante de alto contraste em vez de um desenho de mouse.

### Qualidade

- Trinta e nove testes unitários aprovados, incluindo escala do vídeo original em resoluções e proporções diferentes.
- Android Lint, APK debug e APK de testes instrumentados validados localmente.

## 0.2.2-rc.3 - 2026-11-07

### Corrigido

- Corrigida a falha `IllegalStateException: Tamanho da câmera ainda não configurado` reportada pela `rc.2`.
- O compositor não depende mais de `getOutputSize` ser chamado antes de `getOverlaySettings`, pois Media3 não garante essa ordem.
- Dimensões orientadas da câmera e da saída agora são calculadas antes de iniciar o Transformer e permanecem disponíveis desde a primeira solicitação de overlay.

### Qualidade

- Trinta e sete testes unitários aprovados, incluindo regressão que calcula o overlay da câmera antes da solicitação do tamanho de saída.
- Android Lint, APK debug e APK de testes instrumentados validados localmente.

## 0.2.2-rc.2 - 2026-11-07

### Corrigido

- Removido `Presentation` da sequência da câmera após a validação física mostrar que a mudança de geometria ainda causava `ERROR_CODE_VIDEO_FRAME_PROCESSING_FAILED`.
- O frame da câmera mantém as mesmas dimensões do decoder durante todo o pipeline; o crop central `1:1` ou `4:3` ocorre apenas nas coordenadas de textura do shader.
- A máscara e o crop passam pelo mesmo efeito OpenGL, evitando renegociação de tamanho entre segmentos e mantendo círculo, quadrado e retângulo sem esticar a imagem.
- Mensagens de falha agora incluem a causa técnica OpenGL/codec mais profunda em uma única linha para diagnóstico no aparelho.

### Qualidade

- Trinta e seis testes unitários aprovados, incluindo crop de câmeras verticais e horizontais sem alteração das dimensões do frame.
- Android Lint, APK debug e APK de testes instrumentados validados localmente.

## 0.2.2-rc.1 - 2026-11-07

### Corrigido

- Regressão da `0.2.1` que causava `Video frame processing error` em todas as exportações.
- Crop da câmera transferido para o efeito oficial `Presentation` do Media3; o shader de máscara preserva as dimensões recebidas.
- Círculo e quadrado usam crop central `1:1`, enquanto o retângulo arredondado usa `4:3`, sem esticar a imagem.
- Seta redesenhada como callout azul e branco, sem círculo ou amarelo, com a ponta exatamente no local tocado e orientação automática nas bordas.
- Preview e MP4 agora compartilham os mesmos vetores, geometria, cores e hotspot para dedo, seta e mouse.

### Recuperação

- Erros de exportação agora diferenciam processamento de frame, decoder, encoder, áudio, muxer e entrada/saída, com código técnico curto.
- A cadeia completa da falha é registrada no log e os arquivos brutos continuam preservados para nova tentativa.
- Projetos que falharam na `0.2.1` podem ser reexportados nesta versão sem migração de dados.

### Qualidade

- Trinta e três testes unitários aprovados, incluindo regressões de dimensões da máscara, proporções e ordem dos efeitos, hotspot e inversão da seta e mensagens de exportação.
- Android Lint, APK debug e APK de testes instrumentados validados localmente.
- Release candidate destinada à validação no mesmo aparelho antes da promoção para `0.2.2` estável.

## 0.2.1 - 2026-11-07

### Corrigido

- Câmera circular e quadrada agora usam crop central e escala baseada nos pixels reais da entrada e saída, evitando máscaras ovais.
- Retângulo arredondado usa crop `4:3` sem distorcer a imagem da câmera.
- Apontadores de dedo, seta e mouse foram redesenhados sem os traços amarelos e ganharam destaque pulsante de alto contraste.
- Ajustar o volume não reativa o áudio original enquanto o mute estiver ligado.
- Falhas anteriores ao primeiro frame não geram mais timelines incompletas.

### Adicionado

- Botão `Descartar` durante a gravação, com confirmação explícita, finalização segura da câmera e nenhuma exportação.
- Remoção do projeto e dos arquivos da sessão somente após o usuário confirmar o descarte.

### Qualidade

- Auditoria dos fluxos de importação, preparação, captura, timeline, exportação, cancelamento e recuperação.
- Vinte e seis testes unitários, Android Lint, APK debug e APK de testes instrumentados validados localmente.

## 0.2.0 - 2026-11-07

### Adicionado

- Máscaras circular, quadrada e arredondada aplicadas à câmera no MP4 por shader OpenGL.
- Zoom de `1x` a `4x` na fonte, registrado na timeline e reproduzido na exportação.
- Apontadores temporários de dedo, seta e mouse para destacar regiões do vídeo.
- Migração Room `1 → 2` para persistir os novos eventos sem perder projetos existentes.

### Corrigido

- A opção de proporção `Original` agora respeita a rotação codificada do vídeo e preserva fontes verticais.
- Controles de gravação reorganizados para facilitar o uso com uma mão.

### Qualidade

- Vinte e um testes unitários, Android Lint, APK debug e APK de testes instrumentados validados localmente.

## 0.1.3 - 2026-11-07

### Corrigido

- A câmera gravada agora é desenhada acima do vídeo original no MP4 exportado.
- Ordem das entradas do Media3 alinhada à composição reversa do `DefaultVideoCompositor`.
- Resolução na proporção original passa a usar os metadados da fonte, independentemente da entrada primária.

### Qualidade

- Dois testes de regressão garantem a ordem câmera-frente e vídeo-fundo.
- Quinze testes unitários, Android Lint e APK debug validados localmente.

## 0.1.2 - 2026-11-07

### Corrigido

- Exportação não falha mais ao preparar a matriz de áudio `7 → 2` do Media3.
- Downmix multicanal agora possui fallback estéreo próprio com potência normalizada.
- Canais centrais, LFE e surround são preservados no fallback sem exceder a potência de saída.

### Qualidade

- Três testes de regressão para matriz de sete canais, normalização e canal surround central.
- Treze testes unitários, Android Lint e APK debug validados localmente.

## 0.1.1 - 2026-11-07

### Corrigido

- Solicitação das permissões de câmera e microfone antes do vínculo do preview CameraX.
- Exibição inicial da câmera frontal, com fallback seguro quando ela não estiver disponível.
- Finalização de câmera e microfone sem deixar o projeto permanentemente em `Gravando`.
- Tratamento de erros e timeout de finalização, preservando o material bruto como projeto interrompido.

### Qualidade

- Três testes de regressão para sucesso, erro da câmera e interrupção pelo ciclo de vida.
- Testes unitários, Android Lint e APK debug validados localmente.

## 0.1.0 - 2026-11-07

### Adicionado

- Importação e validação de vídeos locais com cópia privada recuperável.
- Reprodução da fonte com Media3 e preview frontal com CameraX.
- Gravação contínua de câmera e microfone durante pausas e seeks.
- Timeline monotônica com play, pause, seek, mute, volumes e transformações.
- Compilação da timeline em segmentos reproduzíveis e frames congelados.
- Exportação H.264/AAC com picture-in-picture, mixagem estéreo e MediaStore.
- Persistência Room, recuperação de projetos interrompidos e WorkManager foreground.
- Interface Compose para início, preparação, gravação, progresso e compartilhamento.
- Testes unitários da timeline e testes instrumentados de recuperação.
- Gradle Wrapper, Android Lint e documentação de build e validação física.

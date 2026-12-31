# Seu React

Aplicativo Android nativo e offline para criar reações. Em **Criar novo react**, escolha um ou mais vídeos locais. Se escolher vários, o app prepara uma sequência na ordem devolvida pelo seletor, usando a proporção do primeiro vídeo e ajustando os demais por inteiro ao quadro. Você pode pausar ou avançar pela sequência enquanto a câmera grava o comentário. Em qualquer proporção, é possível alternar entre rosto e vídeo em tela cheia durante a gravação. React horizontal, React Reels e DualCam incluem um teleprompter de apoio que nunca é gravado no MP4. O modo DualCam independente grava simultaneamente a câmera traseira em tela cheia e a frontal em uma janela circular. Os resultados são salvos como MP4 em `Filmes/SeuReact` sem capturar a interface do aplicativo.

## Projeto

- [Changelog](CHANGELOG.md)
- [Roadmap](docs/ROADMAP.md)
- [Processo de releases](docs/RELEASES.md)

## Arquitetura

- `ui`: Compose + Material 3, tema próprio, galeria responsiva, estado MVVM e controles da sessão.
- `domain`: projetos, eventos monotônicos e `TimelineCompiler` puro.
- `data`: Room, persistência incremental e recuperação de gravações interrompidas.
- `media/importer`: cópia privada e validação de trilhas com `MediaExtractor`.
- `media/capture`: CameraX grava câmera e microfone continuamente e compõe câmeras concorrentes no modo DualCam.
- `media/export`: Media3 Transformer usa MediaCodec/OpenGL/MediaMuxer internamente, reconstrói a fonte por segmentos, mistura áudio PCM com headroom e compõe picture-in-picture.
- `worker`: exportação cancelável em WorkManager com progresso e notificação foreground.

O MP4 bruto do CameraX contém vídeo da câmera e áudio do microfone em trilhas separadas. O áudio original nunca é recapturado pelo microfone; ele é lido diretamente do arquivo importado. Use fones durante a sessão para minimizar vazamento acústico.

## Timeline

Novos projetos de React exportam em Full HD (1080p) por padrão. Em **Qualidade**, selecione 720p se preferir um arquivo menor. A resolução real da câmera depende da lente e do aparelho.

Todo evento armazena o tempo final relativo a `elapsedRealtimeNanos` e a posição observada da fonte. O compilador gera segmentos com dois relógios independentes:

- timeline final/câmera: sempre avança;
- timeline da fonte: avança durante play, permanece fixa durante pause e muda imediatamente em seek.

Pausas são exportadas como imagens com duração; seeks e repetições viram clipes consecutivos do arquivo original. Transformações, mute, volumes, zoom e apontadores são associados ao segmento vigente.

Durante a gravação, a fonte aceita zoom de `1x` a `4x`, troca ao vivo entre as câmeras frontal e traseira e toque para destacar um ponto com os marcadores Toque, Seta ou Clique. A troca reutiliza a mesma gravação CameraX, mantendo áudio e timeline contínuos. Preview e MP4 usam o mesmo pintor Canvas vetorial e as mesmas curvas de movimento; pressão, trajetória, ondas, glow e partículas são renderizados quadro a quadro sem imagens estáticas. Esses efeitos pertencem à composição e aparecem no MP4 sem incluir os controles da interface. A sessão pode ser finalizada para editar ou descartada, após confirmação, sem gerar um vídeo.

Vídeos locais horizontais, incluindo arquivos em proporções comuns de YouTube como `16:9`, abrem automaticamente em paisagem. O canvas de preparação usa a proporção real da saída; por isso, posição, tamanho e formato circular, quadrado ou arredondado da câmera correspondem ao MP4 exportado. Links, streaming e download direto do YouTube não fazem parte do pipeline offline.

Em **Preparar reação → Layout da reação**, escolha **Meio a meio** para dividir o quadro em duas metades ou **Câmera em 1/3** para dar mais espaço ao vídeo. Nos dois layouts a câmera fica em cima. Para um React vertical, escolha **9:16** em **Proporção**. Durante a gravação, abra **Destaques e ajustes** para trocar de layout ou de lente. O atalho sobre a prévia alterna entre as duas divisões ou, nos layouts com miniatura, entre câmera e vídeo em tela cheia. A timeline guarda cada troca para a pós-edição e a exportação.

Abra **Títulos e adesivos** na pós-edição, após a gravação, para acrescentar textos e adesivos. Cada título pode usar o estilo **Impacto**, **Manchete** ou **Destaque** e uma das quatro fontes locais. Arraste o elemento na prévia para posicioná-lo. Coloque dois dedos sobre ou ao redor do título e faça uma pinça para redimensioná-lo ou gire os dedos para rotacioná-lo. Você também pode ajustar a escala em **Posição e tamanho**. Os ajustes ficam salvos no projeto e aparecem no MP4.

O teleprompter começa oculto. Mostrar ou ocultar o painel guarda sua escolha para a próxima gravação, inclusive após reabrir o app. Ele permite colar um roteiro, escolher uma das três velocidades e pausar, retomar, reiniciar ou ajustar manualmente a posição. O mesmo rascunho é compartilhado entre React horizontal, React Reels e DualCam e permanece salvo localmente. Como o componente pertence somente à interface Compose, ele não entra na captura CameraX nem na composição Media3.

O botão `Gravar com DualCam` abre um fluxo separado, sem vídeo de origem. Quando o aparelho expõe um par concorrente compatível, a câmera traseira ocupa o quadro e a frontal aparece em um círculo que pode ser arrastado, redimensionado e trocado com a câmera principal antes ou durante a gravação. Ao parar, a composição entra automaticamente na pós-edição como uma faixa única; nela é possível dividir, excluir trechos, gerar e estilizar legendas antes de publicar o MP4 em `Filmes/SeuReact`.

Na série candidata `0.3.3-rc`, o DualCam aplica o primeiro ajuste da janela circular imediatamente. Durante um arraste ou uma pinça, o app limita a frequência dos ajustes para reduzir travamentos e aplica o enquadramento final ao soltar os dedos. A prévia usa até 720p e a gravação prioriza HD conforme o suporte do aparelho.

## Requisitos

- Android Studio com JDK 17.
- Android SDK 36 e Build Tools correspondentes.
- Aparelho físico Android 10 (API 29) ou superior, com câmera e microfone.

O modo de reação funciona a partir do Android 10. O DualCam simultâneo requer Android 11 ou superior e um par frontal/traseiro anunciado pelo fabricante como câmera concorrente; aparelhos sem essa capacidade recebem uma mensagem de incompatibilidade sem afetar os demais recursos.

O Gradle Wrapper 8.11.1 está incluído no repositório.

## Compilar e instalar

Para instalar um APK pronto, baixe o arquivo `SeuReact-<versão>.apk` na [página de releases](https://github.com/luizpaulo-antunes/SeuReact/releases). Ao enviar uma tag `v*`, o GitHub Actions executa os testes unitários e o lint, compila o APK e confere o certificado de assinatura antes de publicar. Versões `-rc.` e `-beta.` aparecem como pré-lançamentos.

Para compilar localmente:

1. Abra a raiz no Android Studio e aguarde o sync.
2. Se necessário, defina `sdk.dir=/caminho/do/Android/sdk` em `local.properties`.
3. Execute `./gradlew assembleDebug`.
4. Conecte o aparelho com depuração USB e execute `./gradlew installDebug`.

O app solicita apenas câmera, microfone e, no Android 13+, notificações. A seleção usa Photo Picker; salvar usa MediaStore e não requer permissão ampla de armazenamento.

## Testes

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

Os testes unitários cobrem conversão de eventos, pausa longa, seeks nos dois sentidos, repetição, mute, volume, transformações e duração final. Os testes instrumentados cobrem recuperação de projetos e preservação dos arquivos brutos após falha.

## Validação em aparelho físico

Use vídeos curtos antes dos cenários longos e confira duração, sincronia labial e pontos de seek no MP4 da galeria.

| Cenário | Verificação |
|---|---|
| MP4 vertical e horizontal | letterbox/crop e orientação corretos |
| Troca frontal/traseira | um único MP4 legível, áudio contínuo e espelhamento correto por trecho |
| Estúdio horizontal | abre em paisagem; painel lateral não cobre o canvas; posição da câmera coincide com a saída |
| Troca de camada em retrato, paisagem e quadrado | câmera e vídeo alternam entre tela cheia e janela menor sem salto de frame ou áudio; preview e MP4 coincidem |
| DualCam simultâneo | traseira cheia + frontal circular sem distorção; parar abre timeline e legendas; MP4 final abre com áudio |
| Teleprompter | roteiro rola em React horizontal, Reels e DualCam; pausa e retomada mantêm a linha; texto não aparece no MP4 |
| Formato Original | mesma proporção visual da fonte, incluindo rotação 90°/270° |
| Câmera circular/arredondada | máscara correta no preview e no MP4 |
| Zoom e apontadores | enquadramento e destaque coincidem com a gravação |
| Descartar gravação | câmera finaliza com segurança; projeto é removido e nenhuma exportação inicia |
| Prévia de React após finalizar | pausar a fonte, ampliar o rosto e retomar na gravação; conferir reprodução, áudio, cortes e navegação no editor |
| Pausa de 30 segundos | fonte congelada; câmera e microfone contínuos |
| Muitos seeks | saltos e repetições na ordem realizada |
| Fonte sem áudio | comentário presente e sem falha na composição |
| Cancelar exportação | WorkManager cancela; brutos permanecem no projeto |
| Pouco espaço | erro compreensível; fonte e câmera não são removidas |
| Perda de primeiro plano | projeto marcado como interrompido e recuperável |
| Interrupção de câmera/mic | sessão finalizada com segurança e mensagem de erro |

## Limitações e riscos conhecidos

- O tempo inicial da sessão é ancorado no evento `VideoRecordEvent.Start`; aparelhos podem introduzir pequena latência interna antes do primeiro sample. Valide sincronia por modelo.
- Seek depende da precisão do decoder e dos keyframes do arquivo; Transformer decodifica a partir do ponto seguro e recorta por timestamp.
- O compositor Media3 é uma API marcada como instável; está isolado atrás de `ReactionExporter` para permitir troca por um pipeline MediaCodec/OpenGL próprio.
- O crop e a máscara da câmera usam um efeito OpenGL que preserva as dimensões recebidas do decoder, evitando renegociação entre segmentos. Valide o pipeline nos aparelhos e GPUs que representam o público-alvo.
- Arquivos HDR são tratados pelo comportamento padrão do Transformer; a matriz de validação deve incluir aparelhos e codecs usados pelo público-alvo.
- A disponibilidade do DualCam depende do par de câmeras concorrentes exposto pelo fabricante ao CameraX.

## Privacidade e arquivos

Fontes importadas, vídeos brutos, projetos, áudio de transcrição e exportações permanecem no aparelho. As legendas automáticas são processadas localmente pelo Whisper `base` multilíngue incluído no app e executado via sherpa-onnx, sem enviar áudio à internet. O MP4 final é publicado via MediaStore somente depois que a escrita termina.

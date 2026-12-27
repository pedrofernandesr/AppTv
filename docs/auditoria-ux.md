# Auditoria UX/UI, Acessibilidade e Responsividade — Obsidian Studio (CineTV & CineLive)

> **Escopo Metodológico — Fase 1 (Auditoria 100% Estática):**  
> Esta auditoria foi realizada **exclusivamente por análise estática do código-fonte** (sem execução de comandos ADB, Gradle, builds, emuladores, capturas de tela em hardware real ou modificação de arquivos). Todos os achados, métricas de contraste WCAG 2.1 e cálculos geométricos derivam diretamente dos arquivos inspecionados nesta revisão.

- **Projetos auditados:**
  - **`cinetv/`** (`ui/theme/*`, `ui/components/NeoComponents.kt`, `ui/screens/home/HomeScreen.kt`, `ui/screens/home/HomeViewModel.kt`, `ui/screens/details/DetailsScreen.kt`, `ui/screens/search/SearchScreen.kt`, `ui/screens/player/PlayerScreen.kt`, `MainActivity.kt`, `data/model/TmdbModels.kt`, `data/local/PlaybackHistoryManager.kt`, `data/api/TmdbRepository.kt`, `res/values/*`, `res/drawable/*`, `AndroidManifest.xml`).
  - **`cinelive/`** (`ui/theme/*`, `ui/components/NeoComponents.kt`, `ui/screens/live/LivePlayerScreen.kt`, `ui/screens/live/LiveViewModel.kt`, `MainActivity.kt`, `data/epg/DynamicEpgProvider.kt`, `data/model/LiveModels.kt`, `data/api/ReiDosCanaisRepository.kt`, `res/values/*`, `res/drawable/*`, `AndroidManifest.xml`).
  - **Guia de estilo de referência:** `ESTILO.md` (raiz, `cinetv/ESTILO.md` e `cinelive/ESTILO.md`).
- **Hardware e contexto de referência:** Smart TV TCL Android 11 (`1280×720` @ `213 dpi` = **`960×540 dp`**), TVs `1080p` e `4K`, navegação via controle remoto D-Pad (`TCL_RC902V_M2`) e leitura a **3 metros** de distância.

---

## 1. Resumo Executivo

A migração para o design system **Obsidian Studio** trouxe avanços sólidos: piso tipográfico `>= 14.sp` respeitado integralmente em ambos os aplicativos (zero violações encontradas), ausência total de emojis na UI, uso consistente de algarismos tabulares (`fontFeatureSettings = "tnum"`) em timecodes/EPG e contraste excelente na hierarquia principal (`TextPrimary #F4F6FA` sobre `Bg #0B0D11` = `17,97:1`; `OnFocus #0B0D11` sobre `FocusRing #F5F7FA` = `18,12:1`).

Contudo, a auditoria estática identificou **29 achados** relevantes que impactam usabilidade em sala de estar, acessibilidade WCAG AA / TalkBack, navegação por D-Pad e aderência às diretrizes oficiais de Android TV:

1. **Bloqueios críticos de navegação e segurança de dados:** botões de recuperação de erro inalcançáveis por D-Pad no `CineLive` (`UX-01`), ação `"Do início"` apagando o progresso inteiro de uma série sem confirmação no `CineTV` (`UX-03`), banners Leanback `tv_banner.xml` sem nome legível dos apps no launcher da TV (`UX-02`) e badges `"AO VIVO"` / `"NO AR"` abaixo do contraste WCAG AA (`3,91:1`, `UX-04`).
2. **Overscan, clipping e alvos pequenos:** violações da margem segura de overscan (5% = `48×27 dp` em `960×540 dp`) no Drawer, Grade 4 colunas, TopBar e HUD do Player (`UX-05`), corte das bordas de foco em listas/grades ao escalar cards (`UX-06`) e 7 controles interativos com altura abaixo de `44.dp` (`UX-12`).
3. **Acessibilidade TalkBack e copywriting:** ausência total de `semantics`, `Role`, estado `selected` e `liveRegion` em ambos os apps (`UX-08`), exposição de jargões técnicos e códigos crus de exceção ao usuário final (`UX-13`), sobras de sintaxe terminal `//` no `CineLive` (`UX-17`) e atalhos críticos do `CineLive` completamente indescobríveis (`UX-14`).

### Contagem de Achados por Severidade e Aplicativo

| Severidade | CineTV | CineLive | Ambos | Total |
| :--- | :---: | :---: | :---: | :---: |
| **Crítico** | 1 | 1 | 2 | **4** |
| **Alto** | 2 | 1 | 7 | **10** |
| **Médio** | 2 | 2 | 6 | **10** |
| **Baixo** | 0 | 0 | 5 | **5** |
| **Total** | **5** | **4** | **20** | **29** |

### Matriz de Contraste WCAG 2.1 Verificada (Amostra Crítica)

| Combinação (Texto / Elemento sobre Fundo) | Razão Calculada | Critério WCAG AA | Status |
| :--- | :---: | :---: | :---: |
| `TextPrimary #F4F6FA` sobre `Bg #0B0D11` | **17,97:1** | `>= 4,5:1` | Aprovado |
| `OnFocus #0B0D11` sobre `FocusRing #F5F7FA` | **18,12:1** | `>= 4,5:1` | Aprovado |
| `OnAccent #07131D` sobre `Accent #38BDF8` | **8,75:1** | `>= 4,5:1` | Aprovado |
| `TextSecondary #A6B0C3` sobre `SurfaceFocused #232B3A` | **6,51:1** | `>= 4,5:1` | Aprovado |
| `Accent #38BDF8` sobre `AccentSoft` em `SurfaceElevated` (`#223B4E`) | **5,44:1** | `>= 4,5:1` | Aprovado |
| `Red #E5484D` sobre `Surface #141820` | **4,54:1** | `>= 4,5:1` | Aprovado (limite) |
| `TextMuted #768094` sobre `Surface #141820` | **4,47:1** | `>= 4,5:1` | **Reprovado** (`UX-07`) |
| `TextMuted #768094` sobre `SurfaceElevated #1E2430` | **3,91:1** | `>= 4,5:1` | **Reprovado** (`UX-07`) |
| `TextMuted #768094` sobre `SurfaceFocused #232B3A` | **3,58:1** | `>= 4,5:1` | **Reprovado** (`UX-07`) |
| `White #FFFFFF` sobre `Red #E5484D` (`AO VIVO` / `NO AR` 14.sp) | **3,91:1** | `>= 4,5:1` | **Reprovado** (`UX-04`) |
| `TextPrimary #F4F6FA` sobre `Red #E5484D` (`onError`) | **3,62:1** | `>= 4,5:1` | **Reprovado** (`UX-04`) |
| Trilha `White 22%` sobre `Bg #0B0D11` (`NeoSeekbar` / progresso) | **1,94:1** | `>= 3,0:1` (1.4.11) | **Reprovado** (`UX-18`) |
| `BorderRest #252C3A` sobre `SurfaceElevated #1E2430` | **1,11:1** | `>= 3,0:1` (1.4.11) | **Reprovado** (`UX-18`) |

---

## 2. Achados Detalhados

### Severidade: Crítico

#### UX-01 — Botões de erro (`"Trocar servidor"`) inalcançáveis via D-Pad e tela de falha sem recuperação
- **Eixo:** 3 (Navegação D-Pad & Foco) e 6 (Fluxos Críticos & Estados)
- **App / Tela:** CineLive / `LivePlayerScreen` (overlays `exoPlayerError`, `webViewError` e `errorMessage`)
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:640-693`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1264-1317`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1333-1350`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:423-595`
- **Causa:** Quando `exoPlayerError != null` ou `webViewError != null` e o canal possui múltiplos embeds, o botão `"Trocar servidor"` é renderizado sem nenhum `FocusRequester` e sem `LaunchedEffect` para transferir o foco. O foco permanece em `rootFocusRequester`, cujo `.onKeyEvent` intercepta `DPAD_CENTER`, `DPAD_UP/DOWN`, `DPAD_LEFT` e `DPAD_RIGHT` antes que o foco chegue ao botão — tornando `"Trocar servidor"` **completamente inalcançável por controle remoto**. Além disso, no estado de erro inicial (`errorMessage != null`, linhas 1333–1350), não existe nenhum botão `"Tentar novamente"`, prendendo o usuário em tela morta caso a rede falhe na abertura.
- **Correção sugerida:** Criar um `errorActionFocusRequester` dedicado e transferi-lo via `LaunchedEffect(exoPlayerError, webViewError, errorMessage)` sempre que um overlay de erro estiver visível (e `isDrawerOpen/isCatalogGridOpen` forem falsos); liberar as teclas no `.onKeyEvent` da raiz quando houver overlay de erro ativo (como já faz o `CineTV` em `PlayerScreen.kt:475-477`); adicionar botões acionáveis (`"Tentar novamente"`, `"Trocar servidor"` quando houver mais de 1 fonte e `"Abrir guia"`) em todos os 3 overlays de erro.

#### UX-02 — Banners Leanback (`tv_banner.xml`) de ambos os apps não exibem nome legível no launcher da TV
- **Eixo:** 7 (Identidade Visual & Recursos Android TV)
- **App / Tela:** Ambos / Launcher Android TV (`320×180 dp`)
- **Arquivo:Linha:**
  - `cinetv/app/src/main/res/drawable/tv_banner.xml:34-44`
  - `cinelive/app/src/main/res/drawable/tv_banner.xml:42-64`
- **Causa:** Os dois banners de TV desenham apenas retângulos horizontais abstratos (`<!-- Minimalist wordmark bars -->` e `<!-- Clean geometric studio signal bars -->`) no lugar dos nomes **"CineTV"** e **"CineLive"**. No launcher Android TV (TCL Android 11 / Google TV), o banner `320×180 dp` é o cartão principal do app (muitas vezes sem rótulo de texto externo); os dois apps ficam visualmente quase indistinguíveis a 3 metros e violam as diretrizes oficiais de qualidade Android TV (*TV App Quality — TV-BN*).
- **Correção sugerida:** Substituir as barras abstratas por tipografia vetorial legível (paths convertidos de fonte geométrica limpa ou asset raster xhdpi `640×360 px` / xxhdpi `960×540 px` em `drawable-xhdpi`/`xxhdpi`) exibindo claramente **"CineTV"** (com subtítulo discreto opcional *"Filmes & Séries"*) e **"CineLive"** (com pill legível *"AO VIVO"*), mantendo a paleta Obsidian Studio e margem segura interna de `24 dp`.

#### UX-03 — Ação `"Do início"` apaga todo o histórico da série e `"Remover do histórico"` destrói dados sem confirmação e perde foco
- **Eixo:** 6 (Fluxos Críticos / Perigosos) e 3 (Navegação D-Pad & Foco)
- **App / Tela:** CineTV / `DetailsScreen`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/details/DetailsScreen.kt:297-322`
  - `cinetv/app/src/main/java/com/pedro/cinetv/data/local/PlaybackHistoryManager.kt:187-206`
- **Causa:**
  1. Ao clicar em `"Do início"` (linha 301), o app chama `PlaybackHistoryManager.clearPlaybackPosition(context, item.id)`. Esse método apaga **todas** as chaves `${KEY_POS_PREFIX}${itemId}_*`, `last_season` e `last_episode` da série inteira — e não apenas o episódio selecionado. Um clique acidental faz o usuário perder o progresso de todas as temporadas.
  2. Tanto `"Do início"` quanto `"Remover do histórico"` (linha 315) executam exclusão definitiva imediata sem diálogo de confirmação nem opção de desfazer.
  3. Ao clicar em `"Remover do histórico"`, `savedPos = 0L` e `inContinueWatching = false` removem o próprio botão da composição sem redirecionar o foco para `playButtonFocusRequester`, deixando a tela sem foco ativo.
- **Correção sugerida:** Para `"Do início"`, iniciar a reprodução com `startFromBeginning = true` (ou limpar apenas a chave `_s${season}_e${episode}` do episódio atual, preservando o restante da série). Para `"Remover do histórico"`, exibir um modal compacto de confirmação (foco padrão em `"Cancelar"`, ação destrutiva `"Remover"` em vermelho com contraste AA) e, ao confirmar, chamar `playButtonFocusRequester.requestFocus()` automaticamente.

#### UX-04 — Contraste reprovado em WCAG AA (`3,91:1`) nos badges `"AO VIVO"` / `"NO AR"` e no `onError` do tema (`3,62:1`)
- **Eixo:** 2 (Contraste WCAG AA & Legibilidade a 3m)
- **App / Tela:** Ambos / `CineLive` (Drawer, EPG Banner, Grade 4 colunas, Esportes) e `Theme.kt` (Ambos)
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:177-190` (`NO AR`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:332-345` (`AO VIVO`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:560-575` (`NO AR`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:676-694` (`AO VIVO`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:813-831` (`AO VIVO`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/theme/Theme.kt:20-21`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/theme/Theme.kt:20-21`
- **Causa:** Todos os badges `"AO VIVO"` e `"NO AR"` usam texto `14.sp Bold` em `Color.White (#FFFFFF)` sobre `NeoColors.Red (#E5484D)`, resultando em razão de contraste de **`3,91:1`** — abaixo do mínimo WCAG AA **`4,5:1`** para texto normal (`14.sp` não qualifica como texto grande, que exige `>= 18,66 sp Bold` / `>= 24 sp Regular`). Em `Theme.kt`, `onError = NeoColors.TextPrimary (#F4F6FA)` sobre `error = NeoColors.Red (#E5484D)` cai ainda mais para **`3,62:1`**.
- **Correção sugerida:** Criar o token `RedBadge = Color(0xFFC82832)` para fundos de pills/botões com texto branco (`#FFFFFF` sobre `#C82832` = **`5,52:1`**; `#F4F6FA` sobre `#C82832` = **`5,10:1`**), mantendo `Red = Color(0xFFE5484D)` (ou clareando para `#F05A5F` = `5,41:1` sobre `Surface`) apenas para textos de erro sobre fundos escuros.

---

### Severidade: Alto

#### UX-05 — Violação de Safe Area de overscan (5%) no Drawer, Grade 4 colunas, TopBar e HUD do Player
- **Eixo:** 1 (Responsividade & Layout TV / Overscan)
- **App / Tela:** Ambos / `LivePlayerScreen` (Drawer), `NeoCatalogGridOverlay`, `HomeScreen` (TopBar), `PlayerScreen` (HUD), `DetailsScreen`
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1454` (`start = 22.dp`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:904` (`horizontal = 32.dp, vertical = 22.dp`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeScreen.kt:265` e `410` (`vertical = 14.dp`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/player/PlayerScreen.kt:707` (`horizontal = 44.dp, vertical = 22.dp`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/details/DetailsScreen.kt:167` (`top = 24.dp`)
- **Causa:** Em Smart TVs `960×540 dp`, a zona segura oficial de overscan (5%) exige no mínimo **`48.dp` horizontais** e **`27.dp` verticais** (como documentado em `ESTILO.md:47`). Entretanto:
  - O Drawer do `CineLive` aplica `start = 22.dp`, deixando cabeçalho, chips, logos e botão `"Abrir catálogo em grade"` expostos a corte de até ~26 dp na borda esquerda.
  - A Grade 4 colunas (`NeoCatalogGridOverlay`) usa `horizontal = 32.dp, vertical = 22.dp`.
  - A TopBar da `HomeScreen` usa `vertical = 14.dp` (metade de `SafeV = 28.dp`), cortando a marca `"CineTV"` e as pílulas de filtro no topo em TVs com overscan.
  - O dock inferior do `PlayerScreen` usa `horizontal = 44.dp, vertical = 22.dp` (abaixo de `52.dp / 28.dp`).
- **Correção sugerida:** Padronizar todas as bordas externas de tela com `NeoDimens.SafeH` (`48.dp`) e `NeoDimens.SafeV` (`27.dp` ou `28.dp`), especialmente `start = NeoDimens.SafeH` no conteúdo interno do Drawer, `padding(horizontal = NeoDimens.SafeH, vertical = NeoDimens.SafeV)` na Grade e no HUD do Player, e `top = NeoDimens.SafeV` na TopBar da Home e na `DetailsScreen`.

#### UX-06 — Clipping (corte) das bordas de foco em cards escalados dentro de listas e grades
- **Eixo:** 1 (Responsividade & Layout TV)
- **App / Tela:** Ambos / Drawer (`CineLive`), Grade 4 colunas (`CineLive`), `SearchScreen` (`CineTV`), `HomeScreen` (`CineTV`)
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1483-1487` (`LazyRow` de categorias sem `contentPadding`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1544-1548` (`LazyColumn` de canais sem `contentPadding` horizontal)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:985-988` (`LazyRow` da grade sem `start`/`vertical` padding)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:1009-1014` (`LazyVerticalGrid` sem padding horizontal e apenas `top = 4.dp`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/search/SearchScreen.kt:140-145` (`LazyVerticalGrid` sem padding horizontal)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeScreen.kt:638` (`top = 6.dp` para pôster `198.dp × 1.06 = +5.94 dp` por lado)
- **Causa:** `LazyColumn`, `LazyRow` e `LazyVerticalGrid` aplicam clipping ao próprio viewport. Quando um card focado amplia via `graphicsLayer { scaleX / scaleY }`:
  - No Drawer (`~396.dp × 1.03`), cada `NeoChannelCard` cresce **`+5,94 dp` por lado horizontalmente** com `contentPadding` horizontal `0.dp`, decepando totalmente a borda Pearl White (`2,5 dp`) nas laterais esquerda e direita.
  - Na Grade 4 colunas (`~213.dp × 1.04`), cresce **`+4,27 dp` por lado horizontalmente** e **`+3,6 dp` verticalmente** com `start/end = 0.dp`, cortando as bordas externas das colunas 1 e 4.
  - Na `SearchScreen` (`132.dp × 1.06`), cresce `+3,96 dp` por lado com padding horizontal `0.dp`.
  - Na `HomeScreen` (`CatalogRow`), `198.dp × 1.06` cresce `+5,94 dp` no topo para um `top = 6.dp`, deixando apenas `0,06 dp` de folga (corte subpixel do anel de foco superior).
- **Correção sugerida:** Adicionar `contentPadding` proporcional à expansão máxima do card: mínimo `horizontal = 10.dp, vertical = 10.dp` nas `LazyVerticalGrid`, `horizontal = 8.dp, top = 6.dp, bottom = 16.dp` na `LazyColumn` do Drawer, `horizontal = 6.dp, vertical = 4.dp` nas `LazyRow` de chips e `top = 12.dp, bottom = 14.dp` na `CatalogRow` do `CineTV`.

#### UX-07 — Contraste reprovado em WCAG AA (`3,58:1` a `4,47:1`) para `TextMuted #768094` sobre superfícies elevadas
- **Eixo:** 2 (Contraste WCAG AA & Legibilidade a 3m)
- **App / Tela:** Ambos / `NeoSearchField`, `DetailsScreen`, `NeoEpgBanner`, `NeoSportsDrawerCard`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:764-769` (`NeoSearchField` placeholder sobre `SurfaceElevated` = **`3,91:1`** e sobre `SurfaceFocused` quando focado = **`3,58:1`**)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/details/DetailsScreen.kt:411-415` (`Surface` = **`4,47:1`**)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:405-410` (`"A seguir · ..."` sobre `Surface` = **`4,47:1`**)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:698-703` (`"N sinais"` sobre `Surface` = **`4,47:1`**)
- **Causa:** O token `TextMuted = Color(0xFF768094)` alcança `4,89:1` apenas sobre `Bg #0B0D11`, mas falha no critério WCAG AA (`< 4,5:1`) em todas as superfícies elevadas (`Surface #141820`, `SurfaceElevated #1E2430` e `SurfaceFocused #232B3A`). A 3 metros em painéis de TV com reflexo ambiente, o placeholder da busca e o programa seguinte do EPG perdem legibilidade.
- **Correção sugerida:** Clarear `NeoColors.TextMuted` de `#768094` para `#94A0B6` em ambos os apps (e atualizar `ESTILO.md`), garantindo **`6,74:1`** sobre `Surface`, **`5,90:1`** sobre `SurfaceElevated` e **`5,39:1`** sobre `SurfaceFocused`.

#### UX-08 — Ausência completa de `semantics`, `Role`, estado `selected`, `liveRegion` e acessibilidade de `NeoSeekbar` / `NeoRatingBar`
- **Eixo:** 3 (Navegação D-Pad, Foco e Acessibilidade / TalkBack)
- **App / Tela:** Ambos / Todos os componentes customizados e overlays
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:344-525` (`NeoButton`, `NeoIconButton`, `NeoPillButton`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:539-610` (`NeoSeekbar`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:644-670` (`NeoRatingBar`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:260-335` (`NeoContinueWatchingCard`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/player/PlayerScreen.kt:551-588` (`resumeNotice`, `seekNotice`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:50-87, 212-267` (`NeoCard`, `NeoCategoryChip`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1383-1425` (`Sintonizando`, `NeoEpgBanner`)
- **Causa:** Não há **uma única chamada** a `Modifier.semantics`, `Role`, `stateDescription`, `progressBarRangeInfo` ou `liveRegion` em nenhum dos dois aplicativos:
  - `NeoSeekbar` é um `BoxWithConstraints` focável sem `Role.Slider`, sem `progressBarRangeInfo`, sem leitura do tempo atual/duração e sem dica de uso via controle.
  - `NeoRatingBar` lê apenas `"8.2"` sem contexto (`"Avaliação 8,2 de 10"`).
  - `NeoPillButton`, `NeoCategoryChip` e `NeoButton` usam `Box.clickable` sem `role = Role.Button`/`Role.Tab` e sem `selected = isSelected`, impedindo o TalkBack de anunciar filtros/temporadas/fontes/categorias selecionados.
  - Avisos transitórios (`resumeNotice`, `seekNotice`, `"Sintonizando · Canal"`, `NeoEpgBanner` ao trocar de canal e cards de erro) não possuem `liveRegion`, deixando usuários com leitor de tela sem retorno falado.
- **Correção sugerida:**
  - Em `NeoSeekbar`: aplicar `semantics { contentDescription = "Linha do tempo"; stateDescription = "${formatTime(displayPos)} de ${formatTime(durationMs)}"; progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f); setProgress { ... } }`.
  - Em `NeoRatingBar`: `semantics(mergeDescendants = true) { contentDescription = "Avaliação ${String.format("%.1f", voteAverage)} de 10" }`.
  - Em botões/chips/cards: passar `role = Role.Button` (ou `Role.Tab`), `selected = isSelected`, `semantics(mergeDescendants = true)` nos cards e incluir `% assistido` em `NeoContinueWatchingCard`.
  - Em avisos flutuantes e overlays de erro: adicionar `Modifier.semantics { liveRegion = LiveRegionMode.Polite }` (ou `Assertive` em erros).

#### UX-09 — Risco de foco perdido ou preso em overlays (`Drawer` / `NeoCatalogGridOverlay`) e ao clicar `"Limpar"` na busca
- **Eixo:** 3 (Navegação D-Pad & Foco)
- **App / Tela:** Ambos / `LivePlayerScreen` (Drawer), `NeoCatalogGridOverlay`, `NeoSearchField`
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:357-390` (`safeRequestFocus`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:459-461` (bloqueio na raiz)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1485-1565` (Drawer sem contenção de foco)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:944-1047` (Grade sem vínculo `up` até `"Voltar"` e `up` fixo no chip 0)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:832-854` (botão `"Limpar"`)
- **Causa:**
  1. No `CineLive`, o Drawer e a Grade ficam sobre o `Box` raiz (que permanece `.focusable()`). Nem o Drawer nem a Grade restringem a saída de foco (`focusProperties` / `focusGroup`) e `safeRequestFocus` faz apenas 3 tentativas em ~100 ms durante `AnimatedVisibility`. Se o foco permanecer ou escapar para o `Box` raiz (ex.: `DPAD_RIGHT` no Drawer ou composição lenta em TV de 1.5 GB RAM), a linha 459 retorna `false` ignorando teclas e o usuário fica em um "buraco negro" de foco até pressionar `Back`.
  2. Na Grade (`NeoCatalogGridOverlay`), a linha superior de cards força `up = firstFocusRequester` (sempre chip `index == 0`, ignorando a categoria selecionada) e os chips não definem `up = closeFocusRequester`, dificultando alcançar `"Voltar"` (alinhado à direita) a partir dos chips à esquerda.
  3. No `CineTV` (`NeoSearchField:832-854`), clicar em `"Limpar"` zera `query`, removendo o próprio botão `"Limpar"` da árvore sem devolver o foco ao `searchFocusRequester`.
- **Correção sugerida:** No `CineLive`, condicionar `.focusable(!isDrawerOpen && !isCatalogGridOpen)` na raiz, solicitar foco dentro de um `LaunchedEffect` montado **dentro** do conteúdo do `AnimatedVisibility` (garantindo que o nó já existe na árvore), vincular foco inicial ao chip da categoria selecionada e conectar `up = closeFocusRequester` nos chips da Grade. No `CineTV`, chamar `focusRequester?.requestFocus()` imediatamente ao clicar em `"Limpar"`.

#### UX-10 — Perda de estado/foco na volta à Home, back-stack inconsistente no Player e saída abrupta sem confirmação na Home
- **Eixo:** 3 (Navegação D-Pad & Foco) e 6 (Fluxos Críticos)
- **App / Tela:** CineTV / `MainActivity`, `HomeScreen`, `PlayerScreen`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/MainActivity.kt:42-50, 104`
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeScreen.kt:67-111, 510, 527, 549, 568`
  - `cinetv/app/src/main/java/com/pedro/cinetv/data/local/PlaybackHistoryManager.kt:34-41`
- **Causa:**
  1. **Saída abrupta na Home:** `BackHandler(enabled = currentScreen !is Screen.Home)` em `MainActivity.kt:44` faz com que um único toque acidental em `Back` na `HomeScreen` feche o `CineTV` imediatamente (enquanto o `CineLive` protege com duplo `Back`, e usuários frequentemente apertam `Back` para voltar ao topo ou limpar filtro `Filmes`/`Séries`).
  2. **Back-stack quebrado ao dar Play direto da Home:** Quando o usuário abre um vídeo diretamente da `HomeScreen` (Hero `"Assistir agora"` ou card `"Continuar assistindo"`), apertar `Back` no `PlayerScreen` sempre leva para `Screen.Details(s.item)` (`MainActivity.kt:46, 104`) em vez de voltar à `Home`. Pior: quando veio de `ContinueWatchingItem.toTmdbItem()` (`PlaybackHistoryManager.kt:34-41`), `overview` é vazio, `voteAverage` é `0.0` e `releaseDate` é `null` — exibindo uma `DetailsScreen` quebrada com badge `"----"` e `"Nenhuma sinopse disponível."`.
  3. **Perda de posição e foco ao retornar à Home:** Como `HomeScreen` é desmontada no `when (currentScreen)`, `activeFilter`, `isBannerFocused` e `hasRequestedInitialFocus` resetam a cada retorno, `LaunchedEffect(isBannerFocused)` força `listState.scrollToItem(0, 0)`, e `viewModel.lastFocusedItemId` é gravado em 4 lugares mas **nunca é lido**.
- **Correção sugerida:** Manter uma pilha real de navegação (`backStack: SnapshotStateList<Screen>`) para que `Player` retorne exatamente à tela de origem (`Home` ou `Details`); implementar `Back` na `HomeScreen` para (1) limpar filtro ativo / recolher para o topo se estiver nas fileiras e (2) exigir duplo `Back` com pill in-app antes de fechar o app; mover `activeFilter` e restauração do `lastFocusedItemId` para o `HomeViewModel`.

#### UX-11 — `CineTV` sem `configChanges` no `AndroidManifest.xml` e sem modo fullscreen/imersivo em `themes.xml`
- **Eixo:** 7 (Identidade Visual, Recursos Android TV & Coerência)
- **App / Tela:** CineTV / Aplicação global (`MainActivity`, `AndroidManifest.xml`, `themes.xml`)
- **Arquivo:Linha:**
  - `cinetv/app/src/main/AndroidManifest.xml:23-28`
  - `cinetv/app/src/main/res/values/themes.xml:3-6`
  - Comparativo: `cinelive/app/src/main/AndroidManifest.xml:24-29` e `cinelive/app/src/main/res/values/themes.xml:3-9`
- **Causa:** Diferentemente do `CineLive`, o `AndroidManifest.xml` do `CineTV` não declara `android:launchMode="singleTop"` nem `android:configChanges="keyboard|keyboardHidden|navigation|orientation|screenSize|screenLayout|smallestScreenSize|uiMode"`. Em Smart TVs, reconexão de controle Bluetooth (`TCL_RC902V_M2`), teclado USB ou evento HDMI CEC dispara mudança de configuração `keyboard`/`navigation`, recriando a `MainActivity` — o que **destrói o `currentScreen` (armazenado em `remember` local) e expulsa o usuário do meio de um filme/série de volta para a Home**. Além disso, `themes.xml` não configura `windowFullscreen`, `windowNoTitle` nem `windowContentOverlay`.
- **Correção sugerida:** Alinhar `AndroidManifest.xml` e `themes.xml` do `CineTV` com o `CineLive`, adicionando `launchMode="singleTop"`, `configChanges`, atributos de fullscreen no tema e modo imersivo no `PlayerScreen` (usando `WindowInsetsControllerCompat`).

#### UX-12 — Sete controles interativos com altura abaixo do alvo mínimo confortável de `44.dp`
- **Eixo:** 4 (Alvos Mínimos de Foco/Toque & Piso Tipográfico)
- **App / Tela:** Ambos / `NeoComponents`, `HomeScreen`, `LivePlayerScreen`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:552` (`NeoSeekbar`: **`28.dp`**)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:834-853` (botão `"Limpar"` em `NeoSearchField`: **`~30.dp`**)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:944-977` (botão `"Voltar"` da Grade: **`~36.dp`**)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:255` (`NeoCategoryChip`: **`38.dp`**)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:497` (`NeoPillButton`: **`40.dp`**)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:416` e `HomeScreen.kt:322, 439` (`NeoIconButton`: **`40.dp–42.dp`**)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:683, 1306` (`"Trocar servidor"`: **`~40.dp`**)
- **Causa:** Apesar de todos os textos respeitarem o piso `>= 14.sp`, sete elementos clicáveis/focáveis ficam entre `28.dp` e `42.dp` de altura. Em TVs (alvos visuais a 3 metros) e dispositivos híbridos/toque ou air-mouse, alvos abaixo de `44.dp` reduzem o conforto visual, apertam o anel de foco e aumentam erros de acionamento.
- **Correção sugerida:** Elevar a altura mínima para `>= 44.dp` em todos os controles interativos (`NeoSeekbar` `44.dp` mantendo a trilha centralizada, `NeoPillButton` `44.dp`, `NeoIconButton` padrão `44.dp`, `NeoCategoryChip` `44.dp`, botão `"Voltar"` e `"Trocar servidor"` via `NeoButton` unificado de `44.dp`, e botão `"Limpar"` com `height(40.dp)`/`minHeight(44.dp)` dentro de `NeoSearchField` com altura `56.dp`).

#### UX-13 — Jargões técnicos e códigos crus de exceção expostos ao usuário final
- **Eixo:** 5 (Textos, Copywriting e Português)
- **App / Tela:** Ambos / `LivePlayerScreen`, `NeoComponents` (`CineLive`), `PlayerScreen`, `HomeViewModel`
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:232` (`"Falha na reprodução do stream (${error.errorCodeName})"`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1275` (`"Use o D-pad para alternar de canal."`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:419` (`"Sinal 1/2 · Rei dos Embeds"`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:940` (`"D-Pad navegar  ·  OK assistir"`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/player/PlayerScreen.kt:187` (`"Erro no stream: ${error.message ?: "Fonte inacessível"}"`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/player/PlayerScreen.kt:309` (`"Nenhum stream disponível no momento para este título."`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeViewModel.kt:72` (`e.localizedMessage`)
- **Causa:** Erros de rede e reprodução exibem constantes técnicas em inglês (`ERROR_CODE_IO_BAD_HTTP_STATUS`, `Unable to resolve host...`, `Source error`), jargões (`stream`, `D-pad` / `D-Pad` com capitalização divergente) e nomes internos de agregadores terceiros (`Rei dos Embeds` via `ReiDosCanaisRepository.kt:299, 360`). Usuários comuns em frente à TV não compreendem esses termos nem sabem qual ação tomar.
- **Correção sugerida:** Mapear erros de rede/ExoPlayer para mensagens em português simples e acionáveis (ex.: *"Não foi possível reproduzir este vídeo agora. Tente outra fonte ou verifique sua internet."* e *"Não foi possível carregar o catálogo. Verifique sua conexão e tente novamente."*), trocar `"D-pad"`/`"D-Pad"` por `"Setas"` ou `"Direcional"`, substituir `"stream"` por `"vídeo"` ou `"transmissão"` e exibir `"Alternativo"` / `"Principal"` em vez do nome bruto de scrapers.

#### UX-14 — Atalhos essenciais do `CineLive` (long-press OK, `◀` Guia, `MENU` / botão vermelho) são totalmente indescobríveis
- **Eixo:** 6 (Estados da Interface & Experiência de Primeira Utilização)
- **App / Tela:** CineLive / `LivePlayerScreen` & `NeoEpgBanner`
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:431-595`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:274-428`
- **Causa:** Na tela cheia do `CineLive`, o usuário abre o Drawer pressionando `◀` ou `MENU`, abre a Grade 4 colunas **segurando OK** ou pressionando o botão vermelho (`PROG_RED`) e troca de canal com `▲`/`▼`. Entretanto, nem o `NeoEpgBanner` (exibido por 5 s ao sintonizar) nem uma dica de primeiro acesso informam esses comandos. Um novo usuário nunca descobre que existe um menu lateral ou catálogo em grade sem pressionar teclas aleatoriamente.
- **Correção sugerida:** Adicionar uma linha discreta de dicas de controle na base do `NeoEpgBanner` (ex.: `"◀ Guia  ·  ▲▼ Canais  ·  Segure OK para Grade"`) com alto contraste (`TextSecondary`) e exibir uma pílula leve de boas-vindas nos primeiros 6 segundos do primeiro uso (persistida em `ChannelPreferences`).

---

### Severidade: Médio

#### UX-15 — Hero Banner de `390.dp` ocupa 72% da tela (`540.dp`) e sobrepõe botões invisíveis (`alpha = 0.001f`) à TopBar quando recolhido
- **Eixo:** 1 (Responsividade & Layout TV)
- **App / Tela:** CineTV / `HomeScreen`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeScreen.kt:113-117` (`390.dp` / `80.dp`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeScreen.kt:260-391` (`alpha = 0.001f`)
- **Causa:** Em `960×540 dp`, `390.dp` de altura para o Hero consome `72,2%` da tela, deixando apenas `150.dp` para a `LazyColumn` (cortando pela metade a primeira fileira de pôsteres `198.dp`). Além disso, quando o banner recolhe para `80.dp`, a linha de botões CTA (`46.dp` de altura) permanece renderizada com `alpha = 0.001f` alinhada em `BottomStart` (`y = 30..76 dp`), sobrepondo-se fisicamente à TopBar (`y = 14..54 dp`) — o que gera colisão de hit-testing em toque/TalkBack e comportamento imprevisível na busca direcional 2D durante a transição de altura.
- **Correção sugerida:** Usar altura proporcional à tela (`(maxHeight * 0.58f).coerceIn(290.dp, 340.dp)`, deixando ~`210–230 dp` para exibir a primeira fileira com conforto) e substituir o hack `alpha = 0.001f` por um `FocusRequester` estável na TopBar ou por um `Modifier.focusProperties { canFocus = isBannerFocused }` quando recolhido, redirecionando `up` da primeira fileira para reexpandir o banner de forma controlada.

#### UX-16 — Colisão horizontal de badges (`Categoria` + `"NO AR"`) sobre o logo em `NeoCatalogCard` e risco de overflow na barra do Player
- **Eixo:** 1 (Responsividade & Layout TV)
- **App / Tela:** Ambos / `NeoCatalogCard` (`CineLive`) e `PlayerScreen` (`CineTV`)
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:546-578, 1010`
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/player/PlayerScreen.kt:774-848`
- **Causa:**
  1. Em `960.dp`, cada card da grade de 4 colunas (`GridCells.Fixed(4)`) tem ~`181.dp` de largura interna no tile de logo. Como o pill de Categoria (`Alignment.TopStart`, ex.: `"Filmes e Séries"` ≈ `125.dp`) e o pill `"NO AR"` (`Alignment.TopEnd`, ≈ `62.dp`) ficam soltos no mesmo `Box` sobre o logo, eles **colidem/sobrepõem** (`125 + 62 = 187.dp > 181.dp`) e cobrem o topo da logomarca do canal.
  2. Na linha 3 do HUD do `PlayerScreen`, todos os controles (`Voltar`, `-10s`, `Play/Pause`, `+10s`, `Fonte 1..N`, `Próximo ep`) estão em uma `Row` fixa sem rolagem. Com `4+` fontes ou `fontScale > 1.0`, os botões da direita transbordam para fora da largura útil (`872.dp` em `960.dp`).
- **Correção sugerida:** No `NeoCatalogCard`, posicionar Categoria e `"NO AR"` em uma `Row(horizontalArrangement = Arrangement.SpaceBetween)` acima do logo ou limitar a largura do pill de categoria com `weight(1f, fill = false)` + `Ellipsis`. No `PlayerScreen`, trocar a `Row` de controles por `LazyRow` (ou agrupar `Fonte 1..N` em um único botão/seletor de fonte).

#### UX-17 — Sobras de sintaxe de terminal (`//`) em textos visíveis do `CineLive`, violando `ESTILO.md`
- **Eixo:** 5 (Textos, Copywriting e Português) e 7 (Coerência com `ESTILO.md`)
- **App / Tela:** CineLive / EPG fallback e eventos esportivos (`NeoChannelCard`, `NeoCatalogCard`, `NeoEpgBanner`)
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/data/epg/DynamicEpgProvider.kt:279-280` (`"Transmissão Ao Vivo // $cat"` e `"$todayStr // $timeStr"`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/data/model/LiveModels.kt:139, 144` (`"$badgePrefix // $comp"`)
- **Causa:** `ESTILO.md:13` estabelece explicitamente *"Zero sintaxe de terminal: sem colchetes `[ ... ]`, sem barras `//`"*. Entretanto, os fallbacks de EPG e os objetos de esportes convertidos em `ChannelItem` continuam injetando `" // "` diretamente na interface visível do usuário.
- **Correção sugerida:** Substituir todas as ocorrências de `" // "` por separador tipográfico limpo `" · "` (ex.: `"Transmissão ao vivo · $cat"`, `"$todayStr · $timeStr"`, `"$badgePrefix · $comp"`).

#### UX-18 — Contraste não-textual insuficiente (`< 3,0:1`, WCAG 1.4.11) em trilhas de progresso e bordas de repouso
- **Eixo:** 2 (Contraste WCAG AA & Legibilidade a 3m)
- **App / Tela:** Ambos / `NeoContinueWatchingCard`, `NeoSeekbar`, `DetailsScreen`, `NeoSearchField`, `Color.kt`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:319` (`White 22%` ≈ `1,94:1`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:590` (`White 22%` ≈ `1,94:1`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/details/DetailsScreen.kt:267` (`White 20%` ≈ `1,82:1`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/theme/Color.kt:28` (`BorderRest #252C3A` = `1,11–1,39:1`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/theme/Color.kt:28` (`BorderRest #252C3A` = `1,11–1,39:1`)
- **Causa:** A trilha vazia da `NeoSeekbar` e das barras de progresso (`White` a `20%–22%`) e a borda de controles em repouso (`BorderRest #252C3A`, especialmente crítica no campo de busca `NeoSearchField`) ficam bem abaixo de `3,0:1` (WCAG 2.1 SC 1.4.11 — Contraste de Não-Texto), dificultando perceber a duração restante ou os limites de campos de entrada a 3 metros.
- **Correção sugerida:** Usar `NeoColors.Slate (#64748B)` nas trilhas de progresso vazias (`4,09:1` sobre `Bg` e `3,74:1` sobre `Surface`) e introduzir `BorderInteractive = Color(0xFF5A667E)` (`3,08:1` sobre `Surface`) para inputs (`NeoSearchField`) e botões secundários/chips em repouso.

#### UX-19 — Estado selecionado depende apenas de cor e desaparece quando o chip/pílula recebe foco D-Pad
- **Eixo:** 2 (Contraste & Independência de Cor — WCAG 1.4.1)
- **App / Tela:** Ambos / `NeoPillButton` (`CineTV`) e `NeoCategoryChip` (`CineLive`)
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:475-525` (`NeoPillButton`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:225-267` (`NeoCategoryChip`)
- **Causa:** Em repouso, a única distinção visível a 3 metros entre uma pílula selecionada (`Filmes`, `Temp 2`, `Fonte 1`, `Esportes`) e uma não selecionada é a mudança de cor (`Accent` vs `TextSecondary`, com diferença de borda de apenas `0,5 dp`). Além disso, quando o item selecionado recebe foco D-Pad, ele assume `FocusRing` + `OnFocus` — ficando **100% idêntico** a um item não selecionado focado. O usuário perde a referência visual de qual filtro/temporada/categoria está ativo.
- **Correção sugerida:** Exibir um indicador não dependente apenas de cor (ex.: pequeno ponto sólido `6.dp` ou ícone de check ao lado do rótulo) sempre que `isSelected == true`, preservando-o visível em `NeoColors.OnFocus` mesmo quando o item estiver focado.

#### UX-20 — Container claro `#F1F5F9` apaga logos brancos no `CineLive` e `NeoPosterCard` fica em branco se o pôster falhar no `CineTV`
- **Eixo:** 2 (Contraste sobre imagens & Logos)
- **App / Tela:** Ambos / `NeoChannelCard`, `NeoEpgBanner`, `NeoCatalogCard` (`CineLive`); `NeoPosterCard`, `NeoContinueWatchingCard` (`CineTV`)
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:125, 303, 516` (`Color(0xFFF1F5F9)`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:95-115` (`NeoPosterCard`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:275-305` (`NeoContinueWatchingCard`)
- **Causa:**
  1. No `CineLive`, o fundo `#F1F5F9` (quase branco, salto de contraste de `16,23:1` sobre `Surface #141820`) gera ofuscamento em sala escura na grade de 4 colunas e torna **invisíveis** logotipos PNG monocromáticos brancos frequentemente retornados por APIs de TV.
  2. No `CineTV`, `NeoPosterCard` renderiza apenas `AsyncImage`; se `posterUrl` vier vazio ou falhar por erro de rede, o card aparece como um retângulo escuro vazio sem nenhum texto identificando o filme/série. Já em `NeoContinueWatchingCard`, o gradiente começa apenas em `0.35f`, podendo deixar a linha do título (a ~60% da altura) sobre fundo claro de backdrop com contraste insuficiente.
- **Correção sugerida:** No `CineLive`, adotar um tile neutro de luminância intermediária (`#CBD5E1` suave com borda sutil ou `#262F40` para logos claros — idealmente com detecção simples/fallback ou tom médio `#94A3B8`/`#CBD5E1` com menos brilho que `#F1F5F9`). No `CineTV`, exibir o título do filme/série centralizado como placeholder/error fallback dentro do `NeoPosterCard` (usando `SubcomposeAsyncImage` ou estado `onError`/`posterUrl.isBlank()`) e reforçar o scrim de `NeoContinueWatchingCard` (`0.22f` transparente → `0.55f` `Bg 0.70` → `1.0f` `Bg 0.95`).

#### UX-21 — `NeoSeekbar` e `PlayerScreen` do `CineTV` ignoram `KEYCODE_ENTER` (aceitam apenas `KEYCODE_DPAD_CENTER`)
- **Eixo:** 3 (Navegação D-Pad & Foco)
- **App / Tela:** CineTV / `NeoSeekbar` e `PlayerScreen`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:572`
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/player/PlayerScreen.kt:489`
- **Causa:** Ao contrário do `CineLive` (que trata `KEYCODE_DPAD_CENTER || KEYCODE_ENTER`), o `PlayerScreen` e a `NeoSeekbar` do `CineTV` verificam somente `KEYCODE_DPAD_CENTER`. Em controles Bluetooth alternativos, teclados e comandos HDMI-CEC que emitem `KEYCODE_ENTER`, o usuário não consegue abrir o HUD nem confirmar o salto de tempo na seekbar.
- **Correção sugerida:** Aceitar `KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER` em ambos os pontos.

#### UX-22 — Estados vazios ausentes ou enganosos e botão `"Próximo ep"` sem validação de fim de temporada
- **Eixo:** 6 (Estados da Interface)
- **App / Tela:** Ambos / `LivePlayerScreen`, `NeoCatalogGridOverlay`, `SearchScreen`, `DetailsScreen`, `PlayerScreen`, `HomeScreen`
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1544-1565` (Drawer sem empty state)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:1009-1047` (Grade sem empty state)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/search/SearchScreen.kt:50-60, 133` e `TmdbRepository.kt:85-89` (erro de rede tratado como 0 resultados)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/details/DetailsScreen.kt:401-415` (`"Episódios carregando ou indisponíveis."` após `isLoadingEpisodes == false`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/player/PlayerScreen.kt:840-845` (`"Próximo ep"` incrementa `episode + 1` sem checar total da temporada)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeScreen.kt:491-570` (`CatalogRow` renderiza cabeçalho mesmo com `items` vazio)
- **Causa:** Categorias sem canais (ex.: `"Realitys"`/`"Séries"` adicionadas em `ReiDosCanaisRepository.kt:211` quando a API complementar falha) deixam o Drawer e a Grade em branco; a busca engole exceções de rede e afirma que o filme não existe; a tela de detalhes diz `"carregando"` quando já terminou e não oferece retry; `"Próximo ep"` no último episódio da temporada leva o usuário a erro garantido.
- **Correção sugerida:** Adicionar cards de estado vazio informativos no Drawer e na Grade; diferenciar erro de rede de busca vazia em `SearchScreen` (retornando `Result<List<TmdbItem>>`); atualizar o estado vazio de episódios com botão `"Tentar novamente"`; ocultar `CatalogRow` quando `items.isEmpty()`; passar o total de episódios da temporada para exibir `"Próximo episódio"` somente quando houver próximo episódio válido.

#### UX-23 — Loaders estáticos no `CineLive` (parecem travados) e `Toast` nativo do sistema fora do design system
- **Eixo:** 6 (Estados da Interface) e 7 (Coerência Visual)
- **App / Tela:** CineLive / `LivePlayerScreen`
- **Arquivo:Linha:**
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1352-1408` (`Sintonizando sinal...` e `Sintonizando · Canal` com bolinha estática)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:415` (`Toast.makeText(...)`)
- **Causa:** Os indicadores de sintonia exibem apenas um `Box` circular azul estático (`8–10 dp`), sem `CircularProgressIndicator` nem pulsação — quando uma sintonia WebView/HLS demora 4–8 segundos, o app aparenta estar congelado. Já o aviso de saída usa `Toast` nativo do Android, que no Android TV 11 aparece pequeno, cinza claro e desalinhado do Obsidian Studio.
- **Correção sugerida:** Substituir o ponto estático por `CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp), color = NeoColors.Accent)` (respeitando movimento reduzido) e substituir o `Toast` por uma pílula flutuante Obsidian Studio no topo/rodapé com `liveRegion = LiveRegionMode.Polite`.

#### UX-24 — Ausência de respeito explícito à preferência de movimento reduzido (`ANIMATOR_DURATION_SCALE`)
- **Eixo:** 3 (Acessibilidade & Movimento)
- **App / Tela:** Ambos / `NeoComponents`, `LivePlayerScreen`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:61-75, 421-435`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:55-76, 480-500`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1422-1440, 1587-1590`
- **Causa:** Embora o Compose escale a duração de `tween(...)` via `MotionDurationScale` quando o usuário desativa animações no sistema (`ANIMATOR_DURATION_SCALE == 0f`), os fatores de zoom (`1.06f` / `1.08f`) e os deslocamentos (`slideInHorizontally`, `slideInVertically`) continuam provocando saltos bruscos de geometria.
- **Correção sugerida:** Criar um `CompositionLocal` (`LocalReducedMotion`) lendo `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`: quando ativo, fixar `scale = 1f` (mantendo o foco claro por anel Pearl White + cor de fundo) e trocar `slideIn`/`slideOut` por `EnterTransition.None`/`ExitTransition.None` ou `fadeIn`/`fadeOut` curto.

---

### Severidade: Baixo

#### UX-25 — Inconsistências de português, abreviações, pluralização e placeholders literais (`"----"`, `"SEM TÍTULO"`)
- **Eixo:** 5 (Textos, Copywriting e Português)
- **App / Tela:** Ambos / `TmdbModels`, `NeoComponents`, `DetailsScreen`, `PlayerScreen`, `TmdbRepository`, `ReiDosCanaisRepository`, `LivePlayerScreen`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/data/model/TmdbModels.kt:21, 24` (`"SEM TÍTULO"` em caixa alta e `year = "----"` renderizado como badge literal porque `isNotBlank()` é `true`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:233, 306`, `DetailsScreen.kt:257, 353`, `PlayerScreen.kt:720, 843` (mistura de `"T1 · Ep 1"`, `"T1E1"`, `"Temp 1"`, `"Ep 1"` e `"Próximo ep"`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/data/api/TmdbRepository.kt:189` (erro gramatical no mock: `"o único testemunha"` em vez de `"a única testemunha"`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/data/api/ReiDosCanaisRepository.kt:211` (`"Realitys"`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:1460` e `NeoComponents.kt:922-926` (sem singular: `"1 canais"`, `"1 eventos"`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/screens/live/LivePlayerScreen.kt:415` (`"VOLTAR"` em caixa alta vs `"Voltar"` no restante da UI)
- **Causa:** Pequenas inconsistências de redação e ausência de pluralização dinâmica quebram o acabamento editorial dos dois apps.
- **Correção sugerida:** Alterar `TmdbItem.year` para `""` quando nulo (para não renderizar badge `"----"`), usar `"Sem título"`, padronizar séries em formato único amigável (`"T1 · Ep 1"` ou `"Temp. 1 · Ep. 1"` e `"Próximo episódio"`), corrigir `"a única testemunha"`, trocar `"Realitys"` por `"Reality Shows"`, tratar singular/plural (`1 canal` / `N canais`, `1 evento` / `N eventos`) e unificar capitalização em Sentence Case.

#### UX-26 — Ícones `ic_launcher.xml` não utilizam `<adaptive-icon>` (API 26+) e extrapolam a zona segura circular
- **Eixo:** 7 (Identidade Visual & Recursos Android TV)
- **App / Tela:** Ambos / `ic_launcher.xml` e `AndroidManifest.xml`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/res/drawable/ic_launcher.xml:12-17` e `AndroidManifest.xml:18`
  - `cinelive/app/src/main/res/drawable/ic_launcher.xml:12-17` e `AndroidManifest.xml:18`
- **Causa:** Ambos os projetos têm `minSdk = 26`, mas apontam `android:icon` diretamente para um `<vector>` plano `108×108 dp` cujo quadro interno ocupa `14..94 dp` — ultrapassando o círculo de zona segura adaptativa (`66 dp`, de `21..87 dp`). Em launchers Android 11+ com máscara circular ou squircle, os cantos do quadro e o indicador vermelho (`78,28` no `CineLive`) sofrem recorte.
- **Correção sugerida:** Migrar para `<adaptive-icon>` em `res/mipmap-anydpi-v26/ic_launcher.xml` (e `ic_launcher_round.xml`) separando `background` (`#0B0D11`) e `foreground` contido estritamente na área segura `21..87 dp`.

#### UX-27 — Divergências de tokens e arquitetura entre `CineTV`, `CineLive` e `ESTILO.md`
- **Eixo:** 7 (Coerência do Design System)
- **App / Tela:** Ambos / `Dimens.kt`, `Color.kt`, `Theme.kt`, `NeoComponents.kt`, `ESTILO.md`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/theme/Dimens.kt:6-30` vs `cinelive/app/src/main/java/com/pedro/cinelive/ui/theme/Dimens.kt:6-29`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/theme/Color.kt:28-30` (`Border` duplicado de `BorderRest`)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/theme/Theme.kt:10` vs `cinelive/app/src/main/java/com/pedro/cinelive/ui/theme/Theme.kt:10` (`primaryContainer` diferente)
  - `ESTILO.md:28-35, 48` (razões de contraste imprecisas: `OnAccent` listado `9.6:1` vs real `8.75:1`; `TextSecondary` listado `> 7.5:1` vs real `6.51:1` em `SurfaceFocused`; `ButtonScale` `1.04f` vs `1.03f` no `CineLive`)
- **Causa:** Os tokens divergem sutilmente entre os dois apps (`SafeH 52/48`, `SafeV 28/27`, `ButtonH 46/44`, `ButtonScale 1.04/1.03`), o `CineLive` não possui um componente `NeoButton` reutilizável (duplicando 3 botões inline em `LivePlayerScreen` e `NeoCatalogGridOverlay` com bordas e alturas diferentes do `CineTV`), e `ESTILO.md` cita métricas não conferidas matematicamente.
- **Correção sugerida:** Harmonizar `NeoDimens`, `NeoColors`, `NeoMotion` e `Theme.kt` entre ambos os apps, remover `NeoColors.Border` duplicado, extrair `NeoButton` no `CineLive` e atualizar `ESTILO.md` com as razões WCAG exatas.

#### UX-28 — `contentDescription` redundante em imagens decorativas e dentro de cards gera leitura duplicada no TalkBack
- **Eixo:** 3 (Acessibilidade / TalkBack)
- **App / Tela:** Ambos / `HomeScreen`, `DetailsScreen`, `NeoComponents`
- **Arquivo:Linha:**
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/home/HomeScreen.kt:209` (backdrop de fundo)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/screens/details/DetailsScreen.kt:128` (backdrop de fundo)
  - `cinetv/app/src/main/java/com/pedro/cinetv/ui/components/NeoComponents.kt:140, 210, 275` (`NeoBackdropCard`, `NeoEpisodeCard`, `NeoContinueWatchingCard`)
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/components/NeoComponents.kt:144, 317, 531, 653, 799` (logos/posters ao lado do nome do canal/evento)
- **Causa:** Backdrops decorativos de fundo expõem nós de imagem com o título do filme para o TalkBack, e `AsyncImage` dentro de cards que já exibem `Text(title)` / `Text(channel.name)` faz o leitor de tela repetir o título duas vezes seguidas.
- **Correção sugerida:** Definir `contentDescription = null` em backdrops puramente decorativos e em imagens de cards que já contêm o título visível (mantendo `contentDescription = title` apenas em `NeoPosterCard`, onde o pôster é o único conteúdo).

#### UX-29 — Strings da UI 100% hardcoded em Kotlin e largura fixa `DrawerW = 440.dp` sem adaptação para 1080p/4K
- **Eixo:** 7 (Recursos Android TV) e 1 (Responsividade TV)
- **App / Tela:** Ambos / `strings.xml` e `CineLive` (`Dimens.kt`, `LivePlayerScreen.kt`)
- **Arquivo:Linha:**
  - `cinetv/app/src/main/res/values/strings.xml:1-3`
  - `cinelive/app/src/main/res/values/strings.xml:1-3`
  - `cinelive/app/src/main/java/com/pedro/cinelive/ui/theme/Dimens.kt:18` e `LivePlayerScreen.kt:1437`
- **Causa:** Todos os rótulos, mensagens de erro e descrições acessíveis estão espalhados em literais Kotlin (apenas `app_name` existe em `strings.xml`). Além disso, `DrawerW = 440.dp` ocupa `45,8%` da largura em `960.dp`, e ao corrigir `start = 48.dp` de overscan (`UX-05`) vale tornar sua largura responsiva (`fillMaxWidth(0.44f).widthIn(min = 380.dp, max = 460.dp)`) para equilibrar `720p`, `1080p` e `4K`.
- **Correção sugerida:** Migrar strings de UI e `contentDescription` para `strings.xml` (com `<plurals>` para contagens de canais/eventos) e parametrizar a largura do Drawer com limites responsivos.

---

## 3. Plano de Correções Agrupadas por Esforço

### Esforço Baixo — Quick Wins (alto impacto, alterações localizadas)
- **`UX-04` (Crítico):** Criar `RedBadge = #C82832` (`5,52:1`) e aplicar em todos os badges `"AO VIVO"` / `"NO AR"` e em `Theme.kt` (`error`/`onError`).
- **`UX-07` (Alto):** Atualizar `TextMuted` para `#94A0B6` (`>= 5,39:1` em todas as superfícies) nos dois apps.
- **`UX-05` (Alto):** Alinhar margens de overscan (`SafeH`/`SafeV`) no Drawer, Grade 4 colunas, TopBar da Home, `DetailsScreen` e HUD do Player.
- **`UX-06` (Alto):** Ajustar `contentPadding` das `LazyRow`, `LazyColumn` e `LazyVerticalGrid` para eliminar corte nas bordas de foco escaladas.
- **`UX-11` (Alto):** Adicionar `configChanges`, `launchMode="singleTop"` e atributos fullscreen no `AndroidManifest.xml` e `themes.xml` do `CineTV`.
- **`UX-12` (Alto):** Elevar para `>= 44.dp` os 7 alvos interativos pequenos (`NeoSeekbar`, `"Limpar"`, `"Voltar"`, `NeoCategoryChip`, `NeoPillButton`, `NeoIconButton`, `"Trocar servidor"`).
- **`UX-13` (Alto) e `UX-17` (Médio):** Reescrever mensagens de erro/dicas em português claro, remover jargões técnicos (`errorCodeName`, `stream`, `D-pad`, `Rei dos Embeds`) e eliminar barras `//` de `DynamicEpgProvider` e `LiveModels`.
- **`UX-18` (Médio):** Trocar trilhas `White 20–22%` por `NeoColors.Slate (#64748B)` e adotar `BorderInteractive (#5A667E)` em campos e botões secundários.
- **`UX-21` (Médio):** Aceitar `KEYCODE_ENTER` junto a `KEYCODE_DPAD_CENTER` em `NeoSeekbar` e `PlayerScreen`.
- **`UX-25` (Baixo) e `UX-28` (Baixo):** Corrigir `year = ""`, `"Sem título"`, pluralização, `"a única testemunha"`, `"Reality Shows"` e limpar `contentDescription` redundante em imagens decorativas.

### Esforço Médio (componentes, foco e UX de fluxos)
- **`UX-01` (Crítico):** Foco automático e navegável nos overlays de erro do `CineLive` + botões `"Tentar novamente"` e `"Abrir guia"`.
- **`UX-02` (Crítico) e `UX-26` (Baixo):** Redesenhar `tv_banner.xml` (320×180 dp) com os nomes **"CineTV"** e **"CineLive"** legíveis a 3 metros e migrar `ic_launcher` para `<adaptive-icon>`.
- **`UX-03` (Crítico):** Preservar histórico de outros episódios ao clicar `"Do início"`, adicionar modal de confirmação em `"Remover do histórico"` e restaurar foco em `playButtonFocusRequester`.
- **`UX-09` (Alto):** Blindar foco dentro do Drawer/Grade (`focusable(!overlayOpen)` na raiz, foco inicial na categoria selecionada, conexão `up` até `"Voltar"`) e devolver foco ao `NeoSearchField` ao clicar `"Limpar"`.
- **`UX-14` (Alto) e `UX-23` (Médio):** Adicionar dicas de controle remoto no `NeoEpgBanner`, onboarding discreto de primeiro uso, `CircularProgressIndicator` nos estados `"Sintonizando"` e substituir `Toast` nativo por pílula Obsidian Studio.
- **`UX-15` (Médio) e `UX-16` (Médio):** Reduzir Hero para altura proporcional (`~58%`), remover sobreposição `alpha = 0.001f`, evitar colisão `Categoria + NO AR` em `NeoCatalogCard` e tornar a barra de controles do Player rolável (`LazyRow`).
- **`UX-19` (Médio) e `UX-20` (Médio):** Adicionar indicador geométrico de seleção (dot/check) preservado sob foco, ajustar tile de logo do `CineLive` e incluir fallback de título no `NeoPosterCard` + scrim reforçado em `NeoContinueWatchingCard`.
- **`UX-22` (Médio):** Implementar empty states no Drawer/Grade, diferenciar erro de rede na busca, retry em episódios vazios, ocultar fileiras vazias e validar último episódio no `"Próximo ep"`.
- **`UX-24` (Médio) e `UX-27` (Baixo):** Suporte a `LocalReducedMotion` (`ANIMATOR_DURATION_SCALE`), extração de `NeoButton` no `CineLive` e sincronização de tokens com `ESTILO.md`.

### Esforço Alto (arquitetura de navegação, acessibilidade sistêmica e i18n)
- **`UX-08` (Alto):** Instrumentação completa de acessibilidade TalkBack (`semantics`, `Role`, `selected`, `progressBarRangeInfo`, `setProgress`, `liveRegion`) em todos os componentes customizados de ambos os apps.
- **`UX-10` (Alto):** Refatoração da navegação do `CineTV` para pilha real (`backStack`), preservação de filtro/scroll/foco (`lastFocusedItemId`) ao voltar à `HomeScreen` e duplo `Back` com confirmação na Home.
- **`UX-29` (Baixo):** Extração integral das strings hardcoded para `res/values/strings.xml` (com `<plurals>`) em ambos os projetos e responsividade adaptativa para `720p` / `1080p` / `4K`.

---

*Fim do relatório de Fase 1 (Auditoria Estática). Nenhum arquivo foi modificado e nenhum comando ADB/Gradle foi executado.*
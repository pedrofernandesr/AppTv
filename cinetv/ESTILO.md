# ESTILO.md — Obsidian Studio (CineTV & CineLive)
# Guia Visual Unificado para Android TV (WCAG AA + Leanback)

Identidade visual moderna de sala de cinema (**Obsidian Studio — Cinema Lounge TV**) aplicada aos aplicativos **CineTV** (Filmes & Séries) e **CineLive** (TV Ao Vivo) em **Kotlin + Jetpack Compose for TV**.

> **Regra Suprema de Engenharia TV:** Navegação previsível por controle remoto, legibilidade imediata a 3 metros de distância (`>= 14.sp`), contraste WCAG 2.1 AA verificado (`>= 4,5:1` texto, `>= 3,0:1` controles/bordas interativas), suporte completo a TalkBack e baixo consumo de memória em Smart TVs (`960×540 dp` / 1.5–2 GB RAM).

---

## 1. Filosofia Visual
- **Direção estética:** Cinema Lounge moderno — superfícies escuras neutras de baixo brilho que deixam pôsteres, backdrops e transmissões ao vivo liderarem a tela, combinadas com geometria orgânica arredondada, tipografia geométrica limpa (`FontFamily.SansSerif`) e foco luminoso em branco pérola.
- **Regras rígidas:**
  - **Zero emojis** em textos, botões ou cabeçalhos (usar ícones vetoriais ou pílulas tipográficas limpas).
  - **Zero sintaxe de terminal:** sem colchetes `[ ... ]`, sem barras `//`, sem fontes monoespaçadas para UI geral.
  - **Formas orgânicas arredondadas:** `RoundedCornerShape` e `CircleShape` com `.clip(shape)` em todos os cards e imagens.
  - **Foco único e cristalino:** anel de foco `2.5.dp` em Pearl White (`#F5F7FA`) nos cards e preenchimento sólido Pearl White com texto escuro (`#0B0D11`) em botões e pílulas focadas.
  - **Independência de cor (WCAG 1.4.1):** estados selecionados exibem marcador geométrico (ponto/indicador) mantido visível mesmo sob foco.
  - **Movimento reduzido:** respeita `Settings.Global.ANIMATOR_DURATION_SCALE` via `LocalReducedMotion` (desativa escalas e deslocamentos quando ativo).

---

## 2. Paleta de Cores (Obsidian Studio — WCAG 2.1 Verificado)

| Token Kotlin | ARGB | Função | Contraste Verificado |
| :-- | :-- | :-- | :-- |
| `Bg` | `#FF0B0D11` | Fundo principal Obsidian fosco | Base |
| `Surface` | `#FF141820` | Superfície elevada para cards, painéis e barras | Base elevada |
| `SurfaceElevated` | `#FF1E2430` | Containers secundários e badges | Base elevada |
| `SurfaceFocused` | `#FF232B3A` | Fundo elevado para cards/linhas em foco | Base focada |
| `Accent` | `#FF38BDF8` | Studio Sky Blue — progresso, ativo, marca, rating, loaders | `8,75:1` com `OnAccent` |
| `AccentPressed` | `#FF0EA5E9` | Estado pressionado do acento | — |
| `AccentSoft` | `#2638BDF8` | Fundo translúcido para filtros/itens selecionados em repouso | `5,44:1` com `Accent` |
| `FocusRing` | `#FFF5F7FA` | Anel de foco D-pad e preenchimento de botão focado | `18,12:1` com `OnFocus` |
| `OnFocus` | `#FF0B0D11` | Texto e ícones sobre `FocusRing` | `18,12:1` (AAA) |
| `OnAccent` | `#FF07131D` | Texto sobre botões `Accent` | `8,75:1` (AAA) |
| `Red` | `#FFF05A5F` | Texto de erro/alerta sobre fundos escuros | `5,41:1` em `Surface` (AA) |
| `RedBadge` | `#FFC82832` | Fundo de pills `AO VIVO` / `NO AR` e ações destrutivas com texto branco | `5,52:1` com `#FFFFFF` (AA) |
| `Green` | `#FF2EA043` | Confirmação / disponibilidade | — |
| `Slate` | `#FF64748B` | Trilhas de progresso/seekbar vazias | `4,09:1` em `Bg` / `3,74:1` em `Surface` (1.4.11) |
| `TextPrimary` | `#FFF4F6FA` | Títulos e textos principais | `17,97:1` em `Bg` (AAA) |
| `TextSecondary` | `#FFA6B0C3` | Sinopses, subtítulos e programação | `6,51:1` em `SurfaceFocused` (AA+) |
| `TextMuted` | `#FF94A0B6` | Dicas sutis, placeholders e metadados secundários | `5,39:1` em `SurfaceFocused` (AA) |
| `BorderRest` | `#FF252C3A` | Divisória decorativa sutil de `1.dp` | Decorativo |
| `BorderInteractive` | `#FF5A667E` | Borda de inputs, chips e botões secundários em repouso | `3,08:1` em `Surface` (1.4.11) |
| `BorderStrong` | `#FFF5F7FA` | Borda de foco `2.5.dp` | `16,5+:1` |

---

## 3. Geometria, Tipografia, Alvos e Safe Areas
- **Raios padrão:** `RadiusSm = 10.dp`, `RadiusMd = 14.dp`, `RadiusLg = 20.dp`, `RadiusDrawer = 24.dp`, pílulas `RoundedCornerShape(50)` e botões de ícone `CircleShape`.
- **Alvos interativos mínimos:** `>= 44.dp` em todos os botões, chips, campos e `NeoSeekbar`.
- **Tipografia:** `FontFamily.SansSerif`, piso mínimo **`14.sp`**, `fontFeatureSettings = "tnum"` em relógios, EPG e timecodes do player.
- **Safe Area TV (Overscan 5%):** horizontal **`48.dp`**, vertical **`28.dp`** em todas as telas, drawers, grades e HUDs.
- **Movimento:** `tween(180)` suave sem `spring`/`bounce`; escala `1.06f` em pôsteres, `1.04f` em cards de grade e botões (`1.0f` quando `LocalReducedMotion.current` for `true`).

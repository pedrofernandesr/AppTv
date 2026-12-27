# ESTILO.md — Obsidian Studio (CineTV & CineLive)
# Guia Visual Unificado para Android TV

Identidade visual moderna de sala de cinema (**Obsidian Studio — Cinema Lounge TV**) aplicada aos aplicativos **CineTV** (Filmes & Séries) e **CineLive** (TV Ao Vivo) em **Kotlin + Jetpack Compose for TV**.

> **Regra Suprema de Engenharia TV:** Navegação previsível por D-pad, legibilidade imediata a 3 metros de distância (`>= 14.sp`) e baixo consumo de memória em Smart TVs (`960x540 dp` / 1.5–2 GB RAM) prevalecem sempre.

---

## 1. Filosofia Visual
- **Direção estética:** Cinema Lounge moderno — superfícies escuras neutras de baixo brilho que deixam pôsteres, backdrops e transmissões ao vivo liderarem a tela, combinadas com geometria orgânica arredondada, tipografia geométrica limpa (`FontFamily.SansSerif`) e foco D-pad luminoso em branco pérola.
- **Regras rígidas:**
  - **Zero emojis** em textos, botões ou cabeçalhos (usar ícones vetoriais ou pílulas tipográficas limpas).
  - **Zero sintaxe de terminal:** sem colchetes `[ ... ]`, sem barras `//`, sem fontes monoespaçadas para UI geral.
  - **Formas orgânicas arredondadas:** `RoundedCornerShape` e `CircleShape` com `.clip(shape)` em todos os cards e imagens.
  - **Foco único e cristalino:** anel de foco `2.5.dp` em Pearl White (`#F5F7FA`) nos cards e preenchimento sólido Pearl White com texto escuro (`#0B0D11`) em botões e pílulas focadas.

---

## 2. Paleta de Cores (Obsidian Studio)

| Token Kotlin | ARGB | Função |
| :-- | :-- | :-- |
| `Bg` | `#FF0B0D11` | Fundo principal Obsidian fosco |
| `Surface` | `#FF141820` | Superfície elevada para cards, painéis e barras |
| `SurfaceElevated` | `#FF1E2430` | Containers secundários e badges |
| `SurfaceFocused` | `#FF232B3A` | Fundo elevado para cards/linhas em foco |
| `Accent` | `#FF38BDF8` | Studio Sky Blue — progresso, ativo, marca, rating, loaders |
| `AccentPressed` | `#FF0EA5E9` | Estado pressionado do acento |
| `AccentSoft` | `#2638BDF8` | Fundo translúcido para filtros/itens selecionados em repouso |
| `FocusRing` | `#FFF5F7FA` | Anel de foco D-pad e preenchimento de botão focado |
| `OnFocus` | `#FF0B0D11` | Texto e ícones sobre `FocusRing` (contraste 18.2:1) |
| `OnAccent` | `#FF07131D` | Texto sobre botões `Accent` (contraste 9.6:1) |
| `Red` | `#FFE5484D` | Broadcast Crimson — exclusivo para `AO VIVO`, `NO AR` e erros |
| `Green` | `#FF2EA043` | Confirmação / disponibilidade |
| `TextPrimary` | `#FFF4F6FA` | Títulos e textos principais |
| `TextSecondary` | `#FFA6B0C3` | Sinopses, subtítulos e programação (contraste > 7.5:1) |
| `TextMuted` | `#FF768094` | Dicas sutis e metadados secundários |
| `BorderRest` | `#FF252C3A` | Linha estrutural sutil de `1.dp` |
| `BorderStrong` | `#FFF5F7FA` | Borda de foco `2.5.dp` |

---

## 3. Geometria, Tipografia e Safe Areas
- **Raios padrão:** `RadiusSm = 10.dp`, `RadiusMd = 14.dp`, `RadiusLg = 20.dp`, `RadiusDrawer = 24.dp`, pílulas `RoundedCornerShape(50)` e botões de ícone `CircleShape`.
- **Tipografia:** `FontFamily.SansSerif`, piso mínimo **`14.sp`**, `fontFeatureSettings = "tnum"` em relógios, EPG e timecodes do player.
- **Safe Area TV:** horizontal `48.dp–52.dp`, vertical `27.dp–28.dp`.
- **Movimento:** `tween(180)` suave sem `spring`/`bounce`; escala `1.06f` em pôsteres, `1.04f` em cards de grade e botões.

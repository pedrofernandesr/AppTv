# AppTv — CineTV & CineLive (Android TV)

Monorepo com dois aplicativos Android TV em **Kotlin + Jetpack Compose + Media3 ExoPlayer**, projetados para navegação por controle remoto (D-Pad) em Smart TVs com recursos limitados.

- **Dispositivo de referência:** Smart TV TCL, Android 11 (API 30), `1280x720` @ `213 dpi` (`960x540 dp`), controle remoto `TCL_RC902V_M2`, 1.5–2 GB de RAM.
- **Identidade visual:** Neo-Brutalismo Técnico (especificado em [`ESTILO.md`](ESTILO.md)).

---

## Aplicativos

### `cinetv/` — Filmes & Séries On-Demand (`com.pedro.cinetv`)
- **Catálogo TMDB API v3:** Home com Hero Banner retrátil fora da `LazyColumn`, filtros (`INÍCIO`, `FILMES`, `SÉRIES`), tela de Detalhes com seletor de temporadas/episódios e busca multi (`search/multi`).
- **Detecção de séries e filmes:** evita reclassificação incorreta por colisão de IDs numéricos da TMDB — o fallback `getTvDetails` só é executado para itens ambíguos (`mediaType` e `releaseDate` ausentes) com compatibilidade de título.
- **Reprodução:** extração via `MegaEmbedRepository` (`mgeb.lat` / `mgeb.space`, DNS IPv4 preferencial, parser balanceado de `sources` + fallbacks) com reprodução nativa no Media3 ExoPlayer (HLS/MP4) e fallback Headless WebView. `ExoPlayer` e `WebView` são preservados na troca entre episódios (`PRÓXIMO EP`).
- **Histórico local (`PlaybackHistoryManager`):** salva progresso apenas a partir de `4s`, mantém até 20 itens recentes em **Continuar Assistindo**, isola progresso por episódio (`_s{season}_e{episode}`) e, acima de `92%`, limpa o episódio concluído preservando os demais episódios e o ponteiro de última temporada/episódio assistidos.

### `cinelive/` — TV Aberta & Canais Ao Vivo (`com.pedro.cinelive`)
- **Catálogo multi-fonte com modo offline:** API primária (`https://api.reidoscanais.my/`), complemento sem duplicidade (`https://reidosembeds.lat/`, apenas canais ativos/exclusivos) e fallback local em `assets/` (UTF-8 sem BOM).
- **Categorias:** `Todos os Canais` (`id = 0`), ordem prioritária (`Filmes e Séries`, `Canais Abertos`, `Infantil`, `Esportes`, `Documentários`, `Notícias`, `Entretenimento`) e extras (`Realitys`, `Séries`, `Variedades`).
- **Globo Regional:** expande afiliadas da Globo em itens individuais. Afiliadas mapeadas (`rj`, `sp`, `mg`, `ba`, `df`, `go`, `rs`, `am`, `al`, `ms`) vão para `v1.rdembed.lat/<slug>`; demais afiliadas regionais (ex.: MA, PE, CE) utilizam player próprio via `rdcanais.org` / `localhost.tattoo`.
- **Resolução híbrida:** streams diretos (`DIRECT_STREAM_MAP`) ou extraídos (`?m3u8=` / `.m3u8`) rodam em **Media3 ExoPlayer** (`DIRECT_M3U8`); os demais abrem em **WebView endurecida** (`WEB_EMBED`) com `Referer`/`Origin` apropriados.
- **EPG em 3 camadas (`DynamicEpgProvider`):**
  1. EPG oficial da API quando `startTime <= nowSeconds < endTime` (canais exclusivos sem guia real — `now_playing_has_guide = false` ou título `"Sem Guia..."` — não geram placeholder).
  2. Grade horária local por canal (incluindo `GloboNews` antes de `Globo` e cobertura `00:00–00:20` na Globo).
  3. Fallback dinâmico com relógio local (`Transmissão Ao Vivo // <CATEGORIA>`).
- **Persistência & Deep Tune:** restaura o último canal via `ChannelPreferences` (fallback: `sbt` → `tvcultura` → `globo*` → primeiro canal) e aceita o extra `channel_id` em `onCreate` / `onNewIntent`.

---

## Estrutura do Repositório

```text
AppTv/
├── cinetv/                 # Projeto Gradle: Filmes & Séries (com.pedro.cinetv)
│   └── app/src/
│       ├── main/           # Código Kotlin, recursos e AndroidManifest
│       └── test/           # Testes unitários (PlaybackHistoryManager, TmdbClient)
├── cinelive/               # Projeto Gradle: TV Ao Vivo (com.pedro.cinelive)
│   └── app/src/
│       ├── main/           # Código Kotlin, recursos, AndroidManifest e assets JSON
│       └── test/           # Testes unitários (DynamicEpgProvider, Repository, WebView allowlist)
├── ESTILO.md               # Especificação do Design System Neo-Brutalismo Técnico
└── README.md
```

---

## Stack Técnica & Requisitos

- **Ferramentas:** JDK 17, Android SDK 34 (`minSdk 26`, `compileSdk/targetSdk 34`).
- **Principais dependências:**
  - Kotlin `1.9.24`, AGP `8.3.2`, Coroutines `1.8.1`
  - Jetpack Compose BOM `2024.05.00` (compiler `1.5.14`), Material 3
  - Media3 ExoPlayer `1.3.1` (`exoplayer`, `exoplayer-hls`, `ui`)
  - Coil `2.6.0` (`cinelive` configura limite de cache em RAM/disco e `onTrimMemory`)
  - Retrofit `2.11.0`, OkHttp `4.12.0`, Gson
  - `androidx.webkit:webkit:1.11.0` (`cinelive`)
  - `material-icons-extended` (`cinetv`)
  - JUnit `4.13.2` (testes unitários em ambos os apps)

---

## Configuração de Credenciais (`cinetv`)

O `cinetv` lê as credenciais da TMDB API v3 a partir de `cinetv/local.properties` (ignorado pelo Git no `.gitignore` — **nunca commite chaves**):

```properties
# Use pelo menos uma das opções abaixo:
TMDB_READ_ACCESS_TOKEN=seu_token_v4_aqui
TMDB_API_KEY=sua_chave_v3_aqui
```

Caso ambas estejam vazias, o `TmdbRepository` utiliza dados mockados de catálogo para permitir desenvolvimento offline.

---

## Compilação, Testes e Instalação na TV

### Windows (PowerShell)

```powershell
# CineTV — testes unitários + APK debug
Set-Location .\cinetv
.\gradlew.bat testDebugUnitTest assembleDebug

# CineLive — testes unitários + APK debug
Set-Location ..\cinelive
.\gradlew.bat testDebugUnitTest assembleDebug
```

### Linux / macOS

```bash
# CineTV
(cd cinetv && ./gradlew testDebugUnitTest assembleDebug)

# CineLive
(cd cinelive && ./gradlew testDebugUnitTest assembleDebug)
```

### Instalação e Deep Tune via `adb`

```bash
# Instalar APKs debug na Smart TV conectada
adb install -r cinetv/app/build/outputs/apk/debug/app-debug.apk
adb install -r cinelive/app/build/outputs/apk/debug/app-debug.apk

# Abrir CineLive diretamente em um canal específico (deep tune)
adb shell am start -n com.pedro.cinelive/.MainActivity --es channel_id sbt

# (Debug) Simular WebView sem DOCUMENT_START_SCRIPT / WEB_MESSAGE_LISTENER
adb shell am start -n com.pedro.cinelive/.MainActivity --ez simulate_no_features true
```

---

## Mapeamento do Controle Remoto (D-Pad)

### CineTV — Player
| Tecla | Controles ocultos (tela cheia) | Controles visíveis |
| :--- | :--- | :--- |
| `DPAD_CENTER` / `UP` / `DOWN` | Abre HUD de controles | Navega entre seekbar e botões (`DOWN` na linha de botões oculta o HUD) |
| `DPAD_LEFT` / `RIGHT` | Seek rápido `-10s` / `+10s` | Navega ou arrasta na seekbar |
| `MEDIA_PLAY_PAUSE` / `PLAY` / `PAUSE` | Controla reprodução | Controla reprodução |
| `MEDIA_REWIND` / `FAST_FORWARD` | Seek `-10s` / `+10s` | Seek `-10s` / `+10s` |
| `BACK` | Volta para Detalhes | Cancela scrub → oculta HUD |

### CineLive — TV Ao Vivo
| Tecla | Ação (tela cheia) |
| :--- | :--- |
| `DPAD_UP` / `CHANNEL_DOWN` | Canal anterior |
| `DPAD_DOWN` / `CHANNEL_UP` | Próximo canal |
| `DPAD_LEFT` / `MENU` | Abre o Guia Lateral (Drawer) |
| `DPAD_RIGHT` / `INFO` | Exibe banner EPG (5s) |
| `DPAD_CENTER` / `ENTER` (curto) | Play/unmute seguro no embed + exibe EPG |
| `DPAD_CENTER` / `ENTER` (long-press) ou `PROG_RED` | Abre Grade de Catálogo |
| `BACK` | Fecha Grade → fecha Drawer → oculta EPG → duplo clique em `< 2s` encerra o app |

---

## Design System & Segurança

- **Design System ([`ESTILO.md`](ESTILO.md)):** geometria reta (`RectangleShape`), fundo `#0A0A1A`, superfície `#1A1A35`, foco de superfície `#24196B`, acento `#D5E022` com texto `#170E4A` no foco, texto primário `#F4F4F0`, zero emojis na UI, margens seguras contra overscan de TV (`48–52 dp` horizontal / `27–28 dp` vertical).
- **Segurança & Privacidade:**
  - **`cinetv`:** `AppLog` restrito a `BuildConfig.DEBUG`; `TmdbClient` desabilita logging fora de debug e redige `api_key=...` e `Bearer ...` para `REDACTED` em todas as linhas (inclusive em builds debug).
  - **`cinelive`:** `WebViewCompat` (`DOCUMENT_START_SCRIPT` + `WEB_MESSAGE_LISTENER`/`CineBridge`) restrito a `ALLOWED_WEB_EMBED_ORIGINS`; validação de `evt.source === window.parent` e envio de `postMessage` apenas para origens permitidas; `shouldOverrideUrlLoading` valida o host do frame principal mesmo com gesto (`hasGesture`); `allowFileAccess` e `allowContentAccess` desabilitados; negação de permissões de hardware/geolocalização; interceptação de preroll ads com VAST 3.0 vazio e bloqueio de trackers; auto-retry no card `"Tentar novamente"` (máx. 3x, intervalo `>= 3s`); `AppLog` controlado por `BuildConfig.DEBUG`.

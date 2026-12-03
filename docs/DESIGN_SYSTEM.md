# Design System — BaiXols

## 1. Direção Criativa
Minimalista, nativa, acolhedora e levemente divertida (toque solar da **SolskedeLabs**), com zero poluição visual de painéis técnicos.

## 2. Paleta de Cores (`BaiXolsPalette`)
- **Verde Principal (Ação Primária):** `#16A34A`
- **Verde Claro (Destaque/Dark Primary):** `#86EFAC`
- **Acento Solar Discreto:** `#F59E0B`
- **Fundo Claro:** `#F7FAF8` | **Superfície Clara:** `#FFFFFF` | **Texto Escuro:** `#142019`
- **Fundo Escuro:** `#101714` | **Superfície Escura:** `#1C2821` | **Texto Claro:** `#F0F7F2`

## 3. Identidade e Ícones
- **Ícone Adaptativo:** `mipmap-anydpi-v26/ic_launcher.xml` e `ic_launcher_round.xml`.
- **Foreground:** Seta de download com bandeja arredondada e disco solar discreto ao fundo (`drawable/ic_launcher_foreground.xml`).
- **Monocromático (Android 13+ Themed Icons):** `drawable/ic_launcher_monochrome.xml`.
- **Splash Screen Nativa:** `Theme.BaiXols.Splash` via `androidx.core:core-splashscreen` adaptada para tema claro e escuro.
- **Wordmark:** `BaiXolsWordmark` + `BaiXolsSolarMark` (Canvas nativo vetorial).

## 4. Espaçamento e Acessibilidade
- Tokens: `xs=4dp`, `sm=8dp`, `md=16dp`, `lg=24dp`, `xl=32dp`.
- Alvo mínimo de toque em todos os botões, chips e ícones: **48dp** (`BaiXolsSpacing.minTouchTarget`).
- Tipografia escalável conforme preferência de fonte do sistema (`sp`).
- Rótulos semânticos e ícones acompanhados de texto/estado explícito (não depende apenas de cor).

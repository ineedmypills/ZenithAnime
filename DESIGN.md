# Zenith Design Direction (`DESIGN.md`)

## Identity & Character
- **Product**: Zenith, a multiplatform anime and media streaming application for Android, Desktop, and Android TV.
- **Audience**: Anime viewers and home-cinema users focused on high-fidelity video playback (`libmpv`, GPU upscaling shaders) and modular community catalog/media providers.
- **Visual Language**: Material 3 Expressive interface where the artwork of the featured or active title drives the ambient color scheme.

## Adaptive & Interruptible UI Architecture
- **Unified Structural Foundation**:
  - UI and its structural hierarchy are unified across Android, Desktop (JVM), Tablet, and Android TV.
  - Creating parallel platform screens or diverging component trees (e.g. separate `DesktopHomeScreen` vs `MobileHomeScreen`) is prohibited.
  - Form-factor adaptations happen dynamically within the same shared composables via responsive projections (`WindowSizeClass`), flexible containment, and layout transitions.
- **Element Continuity**:
  - Shared components retain their identity and state across layout transitions rather than being swapped for separate platform-specific components.
  - Functional units (Hero Billboard, Poster, Action Buttons, Badges, Information Blocks, Content Carousels, Navigation) maintain their identity and lifecycle, adapting position, shape, padding, and size.
  - The mobile bottom navigation bar transitions into the desktop navigation rail using spring-driven geometry.
- **Interruptible Animations**:
  - Layout transformations, bounds resizes, and window size reflows are interruptible.
  - Powered by Material 3 Expressive spatial springs (`dampingRatio = 0.8f, stiffness = 380f`).
  - When a user resizes a window, docks a pane, or navigates while an animation is in flight, the spring dynamically recalculates velocity from the current position without visual jumps, frozen states, or clipping.
- **Desktop & Widescreen Layouts**:
  - **Widescreen Hero Billboard**:
    - 16:9 / 21:9 hero presentation for expanded viewports.
    - Dual atmospheric scrim: an asymmetric horizontal gradient from surface on the left to transparency on the right (preserving text legibility on the left while keeping artwork unobstructed on the right), combined with a bottom vertical scrim into content rows.
    - Rich metadata presentation on desktop: headline title, score badge, type, year, episode count, 2-3 line synopsis snippet (`TextOverflow.Ellipsis`), and an actionable button row (Watch + Details).
  - **2-Column Split Details**:
    - Side-by-side desktop presentation (`maxWidth >= 840.dp` / `isExpandedWidth`):
      - Left column: elevated poster card with shadow, primary action (`"Watch"` / `ZenithSplitButton`), download manager trigger, and torrent releases.
      - Right column: primary title, original Romaji/English subtitle, metadata badges (Rating, Type, Status, Episodes, Bookmark picker), tags, and catalog description.
      - Reflows into the single-column vertical layout on compact screens without recreating state.
  - **Content Carousels & Auto-Fill Grids**:
    - Responsive card widths (from 140dp on compact to 180-200dp on desktop) with smooth mouse wheel and touch scroll.
    - Multi-column auto-fill catalog grids (`GridCells.Adaptive(minSize = 180.dp .. 200.dp)` on desktop).

## Screen Focal Points & Visual Identity
- **One Focal Point Per Screen**:
  - **Home**: Featured seasonal anime hero billboard (`HeroBanner`) with content-derived dynamic palette.
  - **Details**: 2-column split layout on desktop / hero header on mobile, anchored by the primary Watch split button (`ZenithSplitButton`).
  - **Player**: Edge-to-edge video canvas with auto-hiding HUD controls.
  - **Search / Bookmarks**: Adaptive multi-column poster grid with responsive top filter controls.
- **Identity Motif**:
  - Content-seeded dynamic color harmonization (`DynamicPosterTheme` via `MaterialKolor` `PaletteStyle.Content`, `ColorSpec.SPEC_2025`) paired with the geometric Zenith emblem (`ZenithAppLogo`) and M3 Expressive emphasized typography (`LocalEmphasizedTypography`) for titles, active navigation, and primary actions.

## Color System (R-01, R-25, R-29)
- **Core Palette**: Material 3 tonal surfaces (`surface`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`) with one active primary accent (`primary` / `primaryContainer`) and supporting secondary/tertiary containers for metadata classification.
- **Dynamic Seed**: Extracted from the active anime poster or system wallpaper (Android 12+ Monet) while preserving WCAG AA contrast pairings (`onSurface`, `onPrimary`, `onPrimaryContainer`, `onSecondaryContainer`, `onTertiaryContainer`).
- **Scrims Over Artwork**: Any text placed over anime posters or backdrops uses a multi-stop `scrim` gradient (`0.55f` to `0.92f` alpha in the text zone) or solid tonal pill (`surfaceContainerHighest`) to guarantee >= 4.5:1 contrast across bright and dark poster art.

## Typography (R-06)
- **Scale**: Canonical 15-token Material 3 baseline type scale (`MaterialTheme.typography`) paired with M3 Expressive emphasized weights (`LocalEmphasizedTypography`) for headlines, selected states, badges, and primary CTAs.
- **Casing**: Sentence case and Title Case across all headers, buttons, tabs, and badges. All-caps labels are reserved strictly for domain acronyms (`TV`, `OVA`, `ONA`, `API`, `GLSL`, `PiP`, `CSV`).
- **Monospace**: Reserved strictly for technical diagnostics, shader source metrics, and network URLs/ping readouts.

## Shape & Containment (R-10, R-11, R-12)
- **Shape Hierarchy**:
  - `extraLarge` (28dp): Hero banners, modal sheets, and primary featured cards.
  - `large` (16dp): Standard content cards, poster thumbnails, and settings groups.
  - `medium` (12dp): Action buttons, text fields, and nested list items (`inner = outer - padding`).
  - `small` (8dp) / `CircleShape`: Compact metadata badges and circular icon controls.
- **Backdrop Blur Dose Cap (R-10)**: Haze 2.0 (`Modifier.hazeBlur`) is restricted to at most 1-2 floating chrome layers per screen (navigation bar/rail and top app bar or active modal sheet). Content cards, plaques, and poster grid badges use solid or high-opacity tonal surfaces to preserve foreground readability.

## Motion & Physics (R-19, R-39)
- **Spatial Springs**: Geometry, bounds, scale, and layout transitions use Material 3 Expressive spatial springs (`dampingRatio = 0.8f, stiffness = 380f`).
- **Effects Springs**: Color and opacity transitions use non-overshooting effects springs (`dampingRatio = 1.0f, stiffness = 1600f`).
- **Purposeful Motion**: Every animation responds to user navigation, state transitions, or active loading. Infinite decorative pulses are avoided.

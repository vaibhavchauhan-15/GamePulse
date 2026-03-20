# Design System Strategy: The Kinetic HUD

## 1. Overview & Creative North Star: "The Kinetic HUD"
The Creative North Star for this design system is **The Kinetic HUD**. We are moving away from the static, boxy layouts of traditional dashboards and toward a high-performance, reactive interface that feels like an integrated flight-deck for elite gamers. 

This system breaks the "template" look through **intentional asymmetry** and **data-driven depth**. We treat the screen not as a flat canvas, but as a multi-layered glass cockpit. By overlapping high-contrast typography scales and utilizing "floating" telemetry modules, we create a sense of urgent, real-time power. The goal is "Minimalist but Powerful": every pixel must earn its place, and every neon accent must represent a pulse of data.

---

## 2. Colors & Surface Logic
The palette is rooted in deep obsidian tones to minimize eye strain during long sessions, punctuated by high-frequency RGB accents that denote performance tiers.

### The "No-Line" Rule
To maintain a "Sleek & High-Tech" feel, **1px solid borders are strictly prohibited for sectioning.** We do not "box in" data. Instead, boundaries are defined by shifts in background saturation. Use `surface-container-low` (#10131a) against the `background` (#0b0e14) to create a subtle change in "material" without the visual clutter of lines.

### Surface Hierarchy & Nesting
Treat the UI as a series of physical layers of tinted glass.
- **Base Layer:** `surface` (#0b0e14) — The chassis of the app.
- **Primary Modules:** `surface-container` (#161a21) — Elevated telemetry cards.
- **Active/Hovered States:** `surface-container-high` (#1c2028) — Adds "glow" and focus.
- **Nesting:** Place a `surface-container-highest` component inside a `surface-container-low` section to create a "recessed" or "inset" look, mimicking professional hardware machining.

### The "Glass & Gradient" Rule
Floating elements (modals, tooltips, or top-tier stats) must use **Glassmorphism**. Combine `surface-variant` (#22262f) at 60% opacity with a `backdrop-blur` of 20px. 
**Signature Textures:** Use a subtle linear gradient (45-degree) from `primary` (#8eff71) to `primary-container` (#2ff801) for critical CTAs. This creates a "liquid neon" effect that flat colors cannot replicate.

---

## 3. Typography: Digital HUD Precision
Our typography system uses two distinct voices to create a high-tech editorial feel.

*   **Display & Headlines (Space Grotesk):** This is our "HUD" font. Its sharp, geometric apertures feel engineered. Use `display-lg` (3.5rem) for hero performance metrics (e.g., FPS counters) to create an authoritative focal point.
*   **Body & Titles (Manrope):** A modern sans-serif that balances the sharpness of Space Grotesk. It ensures high readability for complex settings and technical logs.

**Hierarchy as Identity:** Use `label-sm` (Space Grotesk, 0.6875rem) in uppercase with 10% letter spacing for all "system metadata" (e.g., GPU TEMP, CPU LOAD). This mimics military-grade instrumentation.

---

## 4. Elevation & Depth: Tonal Layering
We avoid traditional drop shadows in favor of **Ambient Glows** and **Tonal Lift**.

*   **The Layering Principle:** Stacking `surface-container-lowest` on `surface-container-low` creates a soft, natural lift. No borders required.
*   **Ambient Shadows:** For floating elements, shadows must be a tinted "glow." Use the `surface-tint` (#8eff71) at 5% opacity with a blur of 32px. This mimics the light spill of an RGB-lit keyboard.
*   **The "Ghost Border" Fallback:** If a divider is mandatory for accessibility, use the `outline-variant` token at **15% opacity**. It should be felt, not seen.
*   **Active States:** When a module is "Active," give it a 2px left-side accent in `secondary` (#00e3fd). This provides a clear directional cue without surrounding the element in a box.

---

## 5. Components

### Buttons
*   **Primary:** Gradient fill (`primary` to `primary-container`). Sharp `md` (0.375rem) corners. Text is `on-primary` (#0d6100).
*   **Secondary (Ghost):** No fill. 1px "Ghost Border" using `secondary` at 30% opacity. Text is `secondary`.
*   **Tertiary:** No background. Text in `tertiary` (#ff51fa). Use for low-priority actions like "Clear Logs."

### Telemetry Cards & Lists
*   **The Divider Ban:** Never use lines to separate list items. Use the **Spacing Scale** `spacing-4` (0.9rem) to create clear breathing room, or alternate background shades between `surface-container` and `surface-container-low`.
*   **Glass Cards:** For real-time graphs, use `surface-container` with a 40% opacity and a `backdrop-filter: blur(12px)`.

### Inputs & HUD Elements
*   **Input Fields:** Use `surface-container-lowest` for the field body. On focus, the bottom edge gains a 2px `primary` (#8eff71) "power line" glow.
*   **Data Chips:** Use `secondary-container` (#006875) with `on-secondary` text for status indicators (e.g., "STABLE," "OVERCLOCKED"). 

### System-Specific Components
*   **Pulse Monitor:** A specialized component using a `tertiary` (#ff51fa) sparkline graph. Use the `tertiary-fixed-dim` for a subtle outer glow on the line itself.
*   **Radial Gauges:** Use `secondary` for the "Active" fill and `surface-variant` for the "Empty" track to maintain the high-tech cockpit aesthetic.

---

## 6. Do’s and Don’ts

### Do:
*   **Use Asymmetry:** Place high-value metrics off-center or in unexpected "HUD corners" to create a custom feel.
*   **Embrace Breathing Room:** Use `spacing-12` (2.75rem) between major modules to let the neon accents "pop" against the dark base.
*   **Layer your Glows:** Use the `primary-dim` and `secondary-dim` tokens for background glows to prevent the UI from feeling flat.

### Don’t:
*   **Don't use 100% white:** Use `on-surface` (#ecedf6) for text. Pure white (#ffffff) is too harsh against the obsidian background and causes "vibration" with neon colors.
*   **Don't over-round:** Stick to `md` (0.375rem) for most containers. `full` (9999px) is only for pill-tags and toggles. Excessive rounding ruins the "sharp/high-performance" vibe.
*   **Don't use standard shadows:** Standard grey shadows look "dirty" on a dark-mode performance app. Always tint shadows with the accent colors.
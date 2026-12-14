# Liquid Glass Design System

## Visual direction
The interface should feel immersed in glass, not like ordinary dark UI with a few translucent cards. Apply the same visual language to Home, Dock, folders, App Library, Search, Assistant, Theme Studio, Widget Studio, Lock Screen Studio, and Settings.

## Layers
1. **Canvas:** dark wallpaper-aware background with optional subtle color wash.
2. **Ambient layer:** low-opacity gradient and restrained wallpaper blur.
3. **Glass panels:** translucent tinted surfaces, background blur, soft shadow.
4. **Edge light:** thin inner highlight and low-opacity border.
5. **Content:** high-contrast typography, icons, and controls.
6. **Interaction state:** subtle pressed scale, glow, and spring response.

## Suggested starting palette
- Deep background: `#080A10`
- Raised glass tint: `#171B25`
- Glass highlight: `#FFFFFF` at low opacity
- Primary text: `#F5F7FC`
- Secondary text: `#A8B0C0`
- Accent blue: `#79A9FF`
- Accent violet: `#B39BFF`
- Accent cyan: `#79E4E8`
- Accent pink: `#F0A4D4`

These are starting tokens, not fixed colors. User-selected accent color must propagate consistently.

## Glass component rules
- Use translucent fills and background blur only where supported.
- Add a thin highlight border and subtle inner gradient.
- Use soft shadows for separation, not heavy black outlines.
- Tune opacity dynamically against wallpaper brightness.
- Provide opaque fallback when blur is unavailable or disabled.
- Keep text and icons readable; add a scrim behind content when required.
- Do not stack expensive full-screen blurs. Limit blur to bounded surfaces.

## Components
- GlassSurface
- GlassDock
- GlassFolder
- GlassSearchField
- GlassIconTile
- GlassWidgetFrame
- GlassBottomSheet
- GlassSettingsRow
- GlassSegmentedControl
- GlassSlider
- GlassDialog
- GlassAssistantComposer
- GlassPageIndicator
- GlassLockScreenPreview

All components should share tokens for radius, padding, tint, border, blur, elevation, and motion.

## Typography
Use system font families with clear hierarchy. Support system font scaling and a launcher-specific scale. Avoid ultra-thin weights for small text.

## Motion
- Short spring transitions for press, sheet, folder, and page changes.
- Keep motion responsive and purposeful.
- Respect Reduce Motion.
- Pause ambient animation when not visible.
- No continuous shimmering or expensive animation loops on idle screens.

## Accessibility
- Contrast must remain readable over bright wallpaper.
- Offer Reduce Transparency and Reduce Motion.
- Support large font scale, TalkBack semantics, keyboard navigation where relevant, and touch targets of appropriate size.
- Provide opaque fallback for low-end devices and battery saver.

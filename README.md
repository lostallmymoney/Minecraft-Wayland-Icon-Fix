# Minecraft Wayland Icon Fix

A Fabric mod for Minecraft 26.4.1 that makes the Minecraft icon show up in the GNOME dock and Alt+Tab on Linux
(Ubuntu, Fedora, ...), under XWayland and native Wayland. Client-only, no Fabric API needed.

It also adds a small square button in the bottom-left corner of the title screen. The button shows the current
icon (hover for its file name), and clicking it switches to the next icon. The dock shows the new icon after a
restart, since GNOME does not reload a running app's desktop entry.

Not affiliated with Mojang or Microsoft.

## Installation

Put `wayland-icon-fix-<version>.jar` in your instance's `mods` folder.

Requirements: Minecraft 26.4.1, Fabric Loader 0.19.5 or newer, Java 25.

## Custom icons

Icons live in `config/wayland-icon-fix/` inside your instance. Drop any SVG file there and it joins the rotation,
sorted by file name. It joins the rotation without a restart; the dock shows it after one.

- The SVG needs a `viewBox` attribute on its `<svg>` tag (editors like Inkscape add one), so the dock icon can be
  made square.
- The bundled `Minecraft_2013.svg`, `Minecraft_2016.svg` and `Minecraft_2021.svg` (the default) are restored at
  every launch. To customize one, save it under a different name.

## Why the icon is missing without this mod

GNOME takes a window's icon from the `.desktop` file matching its `app_id` (Wayland) or `WM_CLASS` (X11), and
ignores the icon Minecraft sets on the window itself; mutter does not support the window-icon protocol either.
Vanilla Minecraft's identifier is `com.mojang.minecraft`, which matches no desktop file a player would have, so
GNOME shows a generic icon.

## How it works

There is one code path: desktop entries.

1. **Before Minecraft loads**, the mod keeps one desktop entry and squared SVG per icon in
   `~/.local/share/applications/wayland-icon-fix/` (the dock stretches non-square icons), and copies the
   selected icon's entry into place as `~/.local/share/applications/Minecraft.desktop`, where GNOME matches it
   to the game window. The entries are hidden from the app grid (`NoDisplay=true`) and their `StartupWMClass`
   is `Minecraft`.
2. **When the window is created**, the mod sets SDL's app metadata to name `Minecraft`, the game version, and
   identifier `Minecraft`. SDL turns that into the window's Wayland `app_id` and X11 `WM_CLASS` instance name
   `Minecraft`, with class name `Minecraft-<version>` (e.g. `Minecraft-26.4.1`), so GNOME matches the window to
   the entry and tools that recognize Minecraft by its window class keep working.
3. **When you switch icons**, the mod copies that icon's entry into place; the dock shows it after a restart,
   since GNOME does not reload a running app's entry and mutter has no window-icon protocol.

## Project structure

All code is in `src/main/java/io/github/lostallmymoney/waylandiconfix/`:

| File | Purpose |
| --- | --- |
| `WaylandIconFix.java` | Entrypoint. Prepares icons and desktop entries before Minecraft loads, and switches icons. |
| `IconFolder.java` | The `config/wayland-icon-fix/` folder: bundled icons, listing, saved selection. |
| `DesktopEntries.java` | Writes one desktop entry and squared SVG per icon, and copies the selected entry into place. |
| `SvgRenderer.java` | Renders SVGs to images with [JSVG](https://github.com/weisJ/jsvg). |
| `IconButton.java` | The title-screen button. |
| `mixin/WindowMixin.java` | Sets SDL's app metadata before the window is created. |
| `mixin/TitleScreenMixin.java` | Adds the button to the title screen. |

The bundled icons are in `src/main/resources/assets/wayland-icon-fix/icons/`.

## Files the mod creates

- `config/wayland-icon-fix/`: the icons.
- `config/wayland-icon-fix.properties`: the selected icon.
- `~/.local/share/applications/wayland-icon-fix/`: one desktop entry and squared SVG per icon.
- `~/.local/share/applications/Minecraft.desktop`: the selected icon's entry, copied into place.

Delete that folder and `Minecraft.desktop` after uninstalling the mod.

## Building

Requires Java 17 or newer to run Gradle. The mod is compiled with JDK 25, which Gradle takes from your system or
downloads automatically.

```sh
./gradlew build
```

The mod jar is written to `build/libs/wayland-icon-fix-<version>.jar`.

## License

The mod's code is released under [CC0-1.0](LICENSE). The jar bundles JSVG, which is MIT-licensed. The bundled
icons depict Minecraft artwork, which belongs to Mojang Studios.

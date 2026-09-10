# Minecraft Wayland Icon Fix

A Fabric mod for Minecraft 26.2 that makes the Minecraft icon show up in the GNOME dock and Alt+Tab on Linux
(Ubuntu, Fedora, ...), under XWayland and native Wayland. Client-only, no Fabric API needed.

It also adds a small square button in the bottom-left corner of the title screen. The button shows the current
icon (hover for its file name), and clicking it switches to the next icon. The dock updates immediately.

Not affiliated with Mojang or Microsoft.

## Installation

Put `wayland-icon-fix-<version>.jar` in your instance's `mods` folder.

Requirements: Minecraft 26.2, Fabric Loader 0.19.5 or newer, Java 25.

Each supported Minecraft version has its own branch in this repository: `1.21.11` and `26.2`.

## Custom icons

Icons live in `config/wayland-icon-fix/` inside your instance. Drop any SVG file there and it joins the rotation,
sorted by file name. No restart is needed.

- The SVG needs a `viewBox` attribute on its `<svg>` tag (editors like Inkscape add one), so the dock icon can be
  made square.
- The bundled `Minecraft_2013.svg`, `Minecraft_2016.svg` and `Minecraft_2021.svg` (the default) are restored at
  every launch. To customize one, save it under a different name.

## Why the icon is missing without this mod

Minecraft sets its icon on the game window itself. GNOME ignores such icons, on Wayland and on X11 alike. It
takes the icon from the `.desktop` file whose `StartupWMClass` matches the window's `app_id` (Wayland) or
`WM_CLASS` (X11). Vanilla Minecraft sets no `app_id`, and its `WM_CLASS` is just its window title, so neither
matches a desktop file and GNOME shows a generic icon.

## How it works

Every icon gets an app id, for example `Minecraft_2013.svg` → `wayland-icon-fix.Minecraft_2013`.

1. **Before Minecraft loads**, the mod writes a desktop entry for each icon into
   `~/.local/share/applications/wayland-icon-fix/`, with `StartupWMClass` set to the icon's app id. Next to each
   entry it writes a copy of the SVG padded to a square, because the dock stretches non-square icons. The
   entries are hidden from the app grid (`NoDisplay=true`).
2. **When the window is created**, it gets the selected icon's app id, so GNOME matches it to that icon's entry
   right away. On native Wayland the app id becomes the window's `app_id`. On X11 it goes into the instance part
   of `WM_CLASS`, while the class part stays Minecraft's window title (e.g. `Minecraft* 26.2`), as in vanilla, so
   tools that recognize Minecraft by its window class keep working.
3. **When you switch icons**, the mod changes the instance part of the running window's `WM_CLASS` to the new
   icon's app id, and GNOME immediately shows the new entry's icon. GLFW can't change a Wayland `app_id` after the
   window exists, so under native Wayland the new icon appears on the next launch (the button's tooltip says so).
   In common setups, such as Prism Launcher on GNOME, Minecraft 26.2 runs through XWayland.

The mod also sets the selected icon as the regular window icon, which other desktops (e.g. KDE on X11, Windows)
use.

## Project structure

All code is in `src/main/java/io/github/lostallmymoney/waylandiconfix/`:

| File | Purpose |
| --- | --- |
| `WaylandIconFix.java` | Entrypoint. Prepares icons and desktop entries before Minecraft loads, and switches icons. |
| `IconFolder.java` | The `config/wayland-icon-fix/` folder: bundled icons, listing, saved selection. |
| `DesktopEntries.java` | Writes the desktop entries and squared SVGs, and maps icons to app ids. |
| `X11WindowClass.java` | Sets the window's `WM_CLASS`, at creation and while running (Xlib, called through LWJGL's libffi). |
| `WindowIcon.java` | Sets the regular GLFW window icon. |
| `SvgRenderer.java` | Renders SVGs to images with [JSVG](https://github.com/weisJ/jsvg). |
| `IconButton.java` | The title-screen button. |
| `mixin/WindowMixin.java` | Sets the window's app id at creation and replaces the vanilla window icon. |
| `mixin/TitleScreenMixin.java` | Adds the button to the title screen. |

The bundled icons are in `src/main/resources/assets/wayland-icon-fix/icons/`.

## Files the mod creates

- `config/wayland-icon-fix/`: the icons.
- `config/wayland-icon-fix.properties`: the selected icon.
- `~/.local/share/applications/wayland-icon-fix/`: desktop entries and squared icons. Delete this folder after
  uninstalling the mod.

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

<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmPlayerHider: see the whole lobby, or nobody at all" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-player-hider/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-player-hider%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-player-hider/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-player-hider/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmPlayerHider** gives every player a hotbar item and a command that choose how much of the crowd they see:
everybody, only the important players, or nobody. The choice is kept between visits and applies only in the
worlds you list. Every effect and line a player reads is a plain file, in seven languages.

One jar, nothing else required. PlaceholderAPI is used when present.

**[Download](https://github.com/UXPLIMA/uxm-player-hider/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmplayerhider)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-player-hider/issues)**

## What it does

### Everybody

<img src="docs/images/all.jpg" alt="Five players standing on a stone square in a lobby, all visible" width="100%">

A player who has chosen nothing sees the whole lobby. The tool in the hotbar, or `/hide`, moves to the next
state, and `/hide state <all|important|none>` goes straight to one.

### Important only

<img src="docs/images/important.jpg" alt="The same square with only the three important players left, under the title Important only" width="100%">

Only players with `uxmplayerhider.important`, your staff and friends, stay in sight.

### Nobody

<img src="docs/images/none.jpg" alt="The same square empty, under the title Nobody: the lobby is yours alone" width="100%">

The lobby is theirs alone. Each change runs the titles, sounds, particles and commands you list for that state,
and a cooldown stops the tool being spammed.

### Kept where it matters

The choice is saved, in SQLite by default or in MySQL, MariaDB or PostgreSQL for a network, and comes back on
the next visit. Outside the listed worlds everybody sees everybody, and walking back in restores the choice.

## Install

Download `uxmPlayerHider-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-player-hider/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/`, name your lobby worlds in `config.conf` and run
`/uxmplayerhider reload`. Paper or Folia 26.2 or later, Java 25. More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmplayerhider).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0

# Snake — J2ME (CLDC 1.1 / MIDP 2.0)

A standalone Snake game for keypad phones. One MIDlet, one screen, no menus:
launching the app drops you straight into the game.

Built for the Nokia E51 class of device (240x320, keypad only, S60 3rd
edition), but the layout adapts to any MIDP 2.0 screen.

## Play

| Key | Action |
| --- | --- |
| 2 / 4 / 6 / 8 or arrows | Steer |
| 5 / OK | Start, pause, resume, restart |
| Left soft key | Pause / resume |
| Right soft key | Quit |

Eat the apples to grow. Each apple is 10 points and every four apples make
the snake a little faster (down to a floor of ~65 ms per step). Hitting a
wall or your own body ends the run.

The best score is stored on the phone with `RecordStore`, so it survives
closing the app.

## Build

```
mvn package
```

`target/j2me/Snake.jar` and `target/j2me/Snake.jad` are the installable pair.
The build compiles against the MicroEmulator MIDP/CLDC stub jars, then runs
ProGuard in `-microedition` mode to preverify the bytecode for the phone's
KVM, which is what the old standalone `preverify` tool used to do.

CI (`.github/workflows/build.yml`) builds on every push to `main` and
publishes a release tagged `v<version>` with the jar and jad attached.

## Notes

- No network, no permissions, no signed code required on a jailbroken phone.
- Everything is drawn with `Graphics` primitives and one embedded 32x32 PNG
  icon; there are no other assets.

# Curse Animations

Brings back the animations of two old curses, on your own character. It's purely cosmetic, and only you can see it.

| Turmoil | Berserker | Both at once |
| --- | --- | --- |
| Piety or Zeal | Preserve or Rapid Heal | One of each, at the same moment |
| ![A character hunches over while electricity builds up between the fists, then throws it upwards](docs/turmoil.gif) | ![A character bows down while purple orbs spiral up around them, then throws their fists over their head](docs/berserker.gif) | ![The Turmoil animation with the purple orbs around it](docs/both.gif) |

## Settings

- **Ignore flicking**: an animation only plays if the prayer has been off for this many milliseconds. By default that's 600, which is one game tick. Set it to 0 to play it every time.
- **Turmoil**: turn it on or off for Piety and Zeal, and choose the colour of the electricity.
- **Berserker**: turn it on or off for Preserve and Rapid Heal, and choose the colour of the orbs.

## Good to know

- Turmoil takes 2.2 seconds and Berserker 1.9.
- Your weapon and shield disappear while it plays, like they did in the original.
- Attacking, eating or anything else that moves your character ends it straight away. If you're busy when you turn on the prayer, it waits up to a second for you to be free.
- If you walk or run, your legs keep moving normally and only your upper body plays it.
- It doesn't change your real animation, your menus or your clicks, and it doesn't send anything to the game or the internet.

## How it works

- **Nothing is added to the game.** Everything you see is made from models that are already in it: your own character, the Turmoil bolt that Nex uses, and a plain white ball that becomes the orbs. The plugin itself is only code. The pictures on this page aren't part of it.
- **The character** you see during an animation is a stand-in: a copy of your own model, put into other poses. The plugin hides your real character for that long. It works out which points of the model are arms, legs and so on by comparing frames of the game's own emotes, so it works with any body type and outfit.
- **The movements** are tables of poses in `Movement.java`, traced from recordings of the originals.

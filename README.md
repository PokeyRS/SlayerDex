# SlayerDex

Turns the monsters you kill into a collection. Every species you defeat is caught once and kept
in a personal dex, and repeat kills of that species slowly improve the one you are holding.

## How it works

**Catching.** The first time you get credit for killing a species, you catch it. Your catch rolls
six stats between 0 and 31: Attack, Strength, Defence, Ranged, Magic, Hitpoints. A total of 186 is
a perfect catch.

**Improving.** Every later kill of that species has a 1 in 10 chance to upgrade a single stat to
whatever the monster you just killed rolled, and only when that roll beats what you already have.
A catch never loses ground, so the collection only ever moves forward. Reaching a perfect 186
takes somewhere around 800 kills.

**Shinies.** Every kill has a chance at a shiny variant, starting at 1 in 4096. Killing the same
species without switching builds a streak that improves those odds up to a cap of 1 in 1024.
Switching species resets the streak. A shiny keeps the stats it already had.

**Kill credit.** You are credited when you deal the majority of the damage, so nobody can take a
catch off you. This means a shared boss kill where you dealt less than half the damage will not
currently count.

## The panel

The side panel lists every species you have caught with its stats, the running total out of 186,
and how many of that species you have killed. Perfect catches and shinies are coloured
differently, and hovering a row breaks the stats out by name.

## Storage

Your dex is saved per OSRS account and follows your RuneLite account between clients. Logging into
a different character gives you a separate, empty dex. Nothing leaves your machine except through
RuneLite's own config sync.

## Development

`./gradlew run` launches a development client with the plugin loaded.

`./gradlew runGrindSim` runs a standalone simulation that reports how many kills a perfect
catch actually takes. It is a reference tool for tuning the rates and is not part of the plugin.

## Credits

Icon made by Lorc. Available on https://game-icons.net, licensed under CC BY 3.0.

## License

BSD 2-Clause. See [LICENSE](LICENSE).

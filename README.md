# Visitor List

SkyHanni's Garden visitor shopping list as a small standalone Fabric mod for Hypixel SkyBlock.
It also reads **which crop a visitor wants from the tab list**, before you talk to them.

## What it shows

- **Shopping list:** all items and amounts of the visitors you have opened, added up, with bazaar price and sack count.
- **New visitors:** visitors you have not opened yet, with the crop from the tab list.
- **Visitors:** visitors you have already opened. Click one to leave it out of the shopping list.

The tab list only shows the crop, not the amount. The exact item and amount appear after you open the visitor once.

## Usage

- `/visitorlist` opens the settings. Drag the box to move the list, scroll over it to resize it.
- Click an item to open it in the bazaar. The amount is copied to your clipboard.
- Click an item while an amount sign is open to write the amount into it.

The **Visitors** widget has to be turned on in Hypixel's `/widget` settings.
Sack counts appear after you have opened the matching sack once.
If you also use SkyHanni, turn off its own Visitor Shopping List, otherwise you see two lists.

## Install

Download the jar for your Minecraft version (26.2, 26.3 or 26.4) from the [latest release](https://github.com/MelonKingDe/VisitorListForHenning/releases/latest). Needs Fabric Loader and Fabric API.

## Build

`./gradlew build -Pmc=26.3` (needs Java 25). GitHub Actions builds all versions on every push. A push to `main` with a new `mod_version` in `gradle.properties` creates a release.

## Credits and license

Based on the visitor shopping list of [SkyHanni](https://github.com/SkyHanniStudios/SkyHanni), rewritten in Java and changed.
Licensed under LGPL-2.1, like SkyHanni. See [LICENSE](LICENSE).

# KeroEcon

Set-price economy plugin for Paper 1.21 with a shop, auction house, item selling, PvP stats, TPA, homes, a random-PvP teleport queue and combat tagging. Built by Kero for the Zeno PvP community.

## Features

### Economy

A self-contained, set-price economy stored in SQLite — no external database required.

- `/balance` shows your own balance, or another player's with `/balance <player>`.
- `/baltop` lists the richest players on the server.
- `/pay <player> <amount>` transfers money. A configurable percentage tax can be taken from every payment (`economy.pay-tax-percent`, 0 by default) and there is a minimum payment amount (`economy.min-pay`). You cannot pay yourself.
- Starting balances (`economy.starting-balance`) and the currency symbol shown everywhere (`economy.currency-symbol`) are configurable.
- **Vault hook:** when Vault is installed, KeroEcon registers itself as the economy provider, so any other Vault-aware plugin reads and writes the same balances.

### Selling

Turn items into cash at configured prices.

- `/sell` sells the stack you are holding.
- `/sellall` sells every sellable item in your inventory at once.
- `/worth` previews the total sell value of your inventory without selling anything.
- Prices are set per material under `sell.prices` in `config.yml` (60+ defaults from diamonds to elytra). Items without an explicit price sell for `sell.default-price` — set it to `0` to make unpriced items unsellable.
- **Rank sell multipliers:** players with the permission `keroecon.rank.<key>` get the `sell-multiplier` of the matching entry in `sell`/`ranks` config (e.g. a VIP rank with `sell-multiplier: 1.25` earns 25% more per sale). The last matching entry in the list wins, so list higher ranks lower in the file.

### Shop

A chest-GUI item shop.

- `/shop` opens the main menu. Categories are fully configurable in `config.yml` under `shop.categories`: each has a display name, icon material, slot in the main menu (0–53) and a list of items with material, stack amount and buy price.
- Default categories: PvP Gear, Brewing, Blocks, Farming and Misc.
- Clicking an item buys it if you can afford it; the money goes out of circulation (nothing is paid to a seller).

### Auction house

A player-driven market with `/ah` (aliases `/auction`, `/auctionhouse`).

- List an item by holding it and listing it through the GUI; set any price above `auction.min-price`.
- Limits per seller: `auction.max-listings` active listings at a time (10 by default).
- Listings expire after `auction.listing-hours` (48 by default) and are persisted in SQLite, so they survive server restarts.
- The seller receives a configurable share of the sale price; the rest is burned as tax (`auction.tax-percent`, 5% by default).
- Expired or unsold items are reclaimed through `/ah expired` — nothing is ever lost.

### PvP stats

- Every PvP death updates the victim's and the killer's kill/death counters automatically (stored in SQLite).
- `/stats` (aliases `/stat`, `/kdstats`) shows your kills, deaths and K/D; `/stats <player>` shows another player's.

### Teleport requests (TPA)

- `/tpa <player>` asks to teleport to someone; `/tpahere <player>` asks them to come to you.
- The target accepts with `/tpaccept` or refuses with `/tpadeny`.
- `/tpacancel` withdraws your own pending request; `/tpatoggle` switches incoming requests on or off.
- Configurable guard rails: a cooldown between requests (`tpa.cooldown-seconds`), how long a request stays valid (`tpa.request-timeout-seconds`), a warmup delay before the teleport fires (`tpa.warmup-seconds`), and automatic cancellation if you move or take damage while warming up (`tpa.cancel-on-move`, `tpa.cancel-on-damage`).

### Homes

- `/sethome <name>` saves your current location as a named home.
- `/home <name>` teleports to it, `/homes` lists your homes, `/delhome <name>` deletes one.
- Home name length is capped (`homes.max-name-length`) and each player gets `homes.default-limit` homes — raise it per rank with `home-limit` in the rank's config entry.

### Random PvP queue (RTP)

A fair-fight matchmaking teleport.

- `/rtpq` (alias `/rtpqueue`) puts you in the queue; the next message shows the queue size.
- As soon as two players are queued they are paired: after a configurable countdown (`rtp.countdown-seconds`) each is teleported to a random, safe surface location within `rtp.radius` blocks of the world spawn, `rtp.gap-blocks` apart from each other.
- Safe locations are found with an asynchronous chunk-load search, testing up to `rtp.max-attempts` candidates before giving up.
- Combat tagging applies from the moment you land, so nobody can queue-swap out of the fight.

### Combat tag

Anti-escape protection for PvP.

- Dealing or taking PvP damage tags both fighters for `combat.tag-seconds` (30 by default); further PvP damage re-applies the tag when `combat.refresh-on-damage` is on.
- While tagged, a configurable list of commands is blocked (`combat.blocked-commands` — every escape route like `/spawn`, `/home`, `/tpa`, `/shop`, `/ah`, `/pay` and friends by default).
- Players who log out while tagged die on the spot when `combat.log-death: true`, dropping their items and XP where they stood.

### Spawn

- `/spawn` teleports to the server spawn.
- `/setspawn` (admin, `keroecon.setspawn`) sets the spawn to your current position and world; it is stored in `config.yml` and survives restarts.

### Admin

`/keroecon` (aliases `/ke`, `/ecoadmin`, permission `keroecon.admin`):

- `/keroecon reload` — reload `config.yml` without a restart.
- `/keroecon give <player> <amount>` — add money to a player.
- `/keroecon take <player> <amount>` — remove money from a player.
- `/keroecon set <player> <amount>` — set a player's balance exactly.

### Ranks

Ranks are permission-driven and touch selling and homes only:

- Give a player the permission `keroecon.rank.<key>` (via LuckPerms or any permission plugin) and they get that rank's bonuses.
- Each rank in `config.yml` under `ranks` defines `sell-multiplier` (extra money per sale) and `home-limit` (extra homes).
- The `default` rank applies to everyone; later entries in the list override earlier ones, so order higher ranks last.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/balance` (`/bal`, `/money`) | Show your balance | — |
| `/baltop` | Show the richest players | — |
| `/pay <player> <amount>` | Pay another player | `keroecon.pay` |
| `/sell` | Sell the item in your hand | `keroecon.sell` |
| `/sellall` | Sell every sellable item in your inventory | `keroecon.sell` |
| `/worth` | Show the total sell value of your inventory | `keroecon.sell` |
| `/shop` | Open the item shop | `keroecon.shop` |
| `/ah` (`/auction`, `/auctionhouse`) | Open the auction house | `keroecon.ah` |
| `/stats` (`/kdstats`) | Show PvP stats | `keroecon.stats` |
| `/tpa`, `/tpahere`, `/tpaccept`, `/tpadeny`, `/tpacancel`, `/tpatoggle` | Teleport requests | `keroecon.tpa` |
| `/sethome`, `/home`, `/delhome`, `/homes` | Manage homes | `keroecon.homes` |
| `/rtpq` (`/rtpqueue`) | Join the random PvP teleport queue | `keroecon.rtp` |
| `/spawn` | Teleport to the server spawn | — |
| `/setspawn` | Set the server spawn | `keroecon.setspawn` |
| `/keroecon` (`/ke`, `/ecoadmin`) | Admin command | `keroecon.admin` |

## Requirements

- **Server:** Paper (or a fork) for Minecraft **1.21+** (`api-version: 1.21`)
- **Java:** 21
- **Optional:** [Vault](https://www.spigotmc.org/resources/vault.34315/) — used as a soft dependency for cross-plugin economy access

## Building

```bash
mvn package
```

The jar is written to `target/KeroEcon-<version>.jar`. Drop it into your server's `plugins/` folder.

## Configuration

Everything lives in `plugins/KeroEcon/config.yml`:

- `economy` — starting balance, currency symbol, pay tax and minimum pay
- `sell` — per-material sell prices, fallback `default-price`, and rank multipliers
- `shop` — category names, icons, menu slots and items with amount + price
- `auction` — minimum price, seller tax percent, listing limit and listing duration
- `tpa` — cooldown, request timeout, warmup and cancel-on-move/damage
- `homes` — name length limit and default home limit
- `combat` — tag duration, tag refresh, combat-log death and blocked commands
- `rtp` — arena radius, player gap, countdown and search attempts
- `ranks` — optional ranks keyed by the `keroecon.rank.<key>` permission, each with a `sell-multiplier` and `home-limit`

Player data (balances, homes, stats, auctions) is stored in a SQLite database in the plugin folder — no external database needed.

## License

All rights reserved. © Kero

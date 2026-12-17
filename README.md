# KeroEcon

Set-price economy plugin for Paper 1.21 with a shop, auction house, item selling, PvP stats, TPA, homes, a random-PvP teleport queue and combat tagging. Built by Kero for the Zeno PvP community.

## Features

- **Economy** — set-price economy with `/balance`, `/baltop` and `/pay` (optional pay tax, minimum pay amount). Hooks into **Vault** when present so other plugins can use the same balance.
- **Selling** — `/sell` the item in hand, `/sellall` for the whole inventory, `/worth` to preview value. Prices are configured per material in `config.yml`, with rank-based sell multipliers.
- **Shop** — GUI shop (`/shop`) with configurable categories (PvP gear, brewing, blocks, farming, misc by default), icons, slots and per-item prices.
- **Auction house** — `/ah` GUI with player listings, a configurable tax cut, per-player listing limits and 48-hour listings.
- **PvP stats** — kills, deaths and K/D tracked automatically, viewed with `/stats`.
- **TPA** — `/tpa`, `/tpahere`, `/tpaccept`, `/tpadeny`, `/tpacancel` and `/tpatoggle`, with cooldowns, request timeouts, teleport warmup and cancel-on-move/damage.
- **Homes** — `/sethome`, `/home`, `/delhome`, `/homes` with per-rank home limits.
- **RTP queue** — `/rtpq` pairs two queued players and drops them at random spots in a configurable arena radius for a PvP fight, with a countdown and safe-location search.
- **Combat tag** — players who take or deal PvP damage are tagged for a configurable time; escape commands are blocked and combat-logging kills the player, dropping their items and XP.
- **Spawn** — `/spawn` and `/setspawn`, with spawn stored in the config.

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

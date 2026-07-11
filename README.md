# Shop & Auction House

A GUI-based shop and player auction house plugin for [PowerNukkitX](https://github.com/PowerNukkitX/PowerNukkitX) servers. Players can buy and sell items through category menus, or list items for other players to purchase via a time-limited auction house.

## Features

- **Category-based shop** — items are organized into 11 categories (blocks, ores, ingots, wood, redstone, containers, food, meat, tools, pvp, armor), browsable through an in-game chest GUI.
- **Buy & sell menus** — click-to-buy item listings with quantity selection (1 piece, 1–4 stacks), and a sell screen that lets players click items straight out of their inventory to sell them.
- **Player auction house** — list an item you're holding for a fixed price; other players can browse active listings and purchase them directly. Unsold listings expire automatically and can be collected back.
- **Configurable prices** — all buy/sell prices, item categories, and display names are defined in `config.yml` and editable without touching code.
- **Confirmation screens** — every purchase or sale goes through a confirmation GUI showing price, balance, and quantity before anything is charged.
- **Persistent auctions** — active and expired-but-uncollected auction listings are saved to disk and reloaded on server restart.

## Requirements

- PowerNukkitX server
- Built-in `CoinManager` economy system (balances, transfers, formatting, leaderboard) exposed via `Main.getPlugin().getCoinManager()` — no external economy plugin needed

## Commands

| Command | Description | Permission |
|---|---|---|
| `/shop` | Show shop help | `shop.cmd` |
| `/shop buy` | Open the category selection menu | `shop.cmd` |
| `/shop <category>` | Open a specific category directly (e.g. `/shop tools`) | `shop.cmd` |
| `/shop sell` | Open the sell shop (click items in your inventory to sell) | `shop.cmd` |
| `/auction` | Show auction house help | `auction.cmd` |
| `/auction list` | Browse all active auction listings | `auction.cmd` |
| `/auction sell <price>` | List the item in your hand for the given price | `auction.cmd` |
| `/auction collect` | Collect items from your expired/unsold listings | `auction.cmd` |
| `/balance` | Check your own coin balance | `shop.user` |
| `/balance <player>` | Check another player's balance (self always allowed; checking others requires `shop.admin` or op) | `shop.user` |
| `/pay <player> <amount>` | Send coins to another player | `shop.user` |
| `/topcoin` | Show the top 10 richest players | none (usable by console too) |
| `/addcoin <player> <amount>` | Add coins to a player's balance | `shop.admin` |
| `/removecoin <player> <amount>` | Remove coins from a player's balance | `shop.admin` |

### Available shop categories

```
blocks, ores, ingots, wood, redstone, containers, food, meat, tools, pvp, armor
```

## How it works

### Shop

1. `/shop buy` opens a category menu (chest GUI). Selecting a category opens a paginated listing of buyable items.
2. Clicking an item opens a quantity-selection confirmation screen (1 piece / 1–4 stacks for stackable items).
3. Confirming checks the player's balance and inventory space, then charges coins and gives a clean, unmodified copy of the item (no shop lore or display name attached).
4. `/shop sell` opens the player's inventory in a sell GUI. Clicking a sellable item opens a confirmation screen showing price and total, then credits the player's balance on confirm.

### Auction House

1. `/auction sell <price>` lists the item currently in the player's hand for a flat price, for 5 minutes.
2. `/auction list` shows all active listings. Clicking another player's listing opens a purchase confirmation; clicking your own listing opens a removal confirmation.
3. Listings that expire unsold are marked inactive and can be recovered with `/auction collect`.
4. Auction state is periodically checked so listings expire (and sellers are notified) even if nobody opens `/auction list`.

### Economy / Coins

- `/balance` shows your own balance; `/balance <player>` shows someone else's — checking another player's balance requires `shop.admin` permission or op, otherwise it's rejected.
- `/pay <player> <amount>` transfers coins directly to another player, with checks for a valid positive amount, a sane maximum transaction size, insufficient funds, and paying yourself.
- `/topcoin` prints the top 10 richest players server-wide (works from console too, since it doesn't require a player sender).
- `/addcoin <player> <amount>` and `/removecoin <player> <amount>` are admin-only balance adjustment commands, restricted to `shop.admin` or op. `/removecoin` will refuse to take more than a player currently has.
- All amounts are validated against a shared maximum transaction size to prevent absurd values, and every balance change is echoed back to the affected player if they're online.

## Configuration

Prices, item IDs, categories, and display names live in `config.yml` under `shop.prices.buy.*` and `shop.prices.sell.*`, and are seeded with sensible defaults on first run via `createDefault()`. Messages (permission errors, insufficient funds, etc.) are also configurable under `shop.message.*`.

Example:

```yaml
shop:
  prices:
    buy:
      diamond: 150.0
    sell:
      diamond: 100.0
```

Auction listings are persisted separately under `auction.items.*` and are managed automatically — you shouldn't need to edit this section by hand.

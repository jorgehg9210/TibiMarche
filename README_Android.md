# TibiMarché – Android App

> **Note:** TibiMarché is a school project. The official Tibia Rules do not allow trading Tibia items for real money, so this store is a concept built for a course and does not sell real items. All payments run in Stripe **test mode**.

## What is Tibia?

**Tibia** is one of the oldest online role-playing games (MMORPGs) in the world. It was created by four students at the University of Regensburg in Germany and went online on **January 7, 1997**. The students later founded the company **CipSoft** in 2001 to keep developing it.

Almost 30 years later, Tibia is still running and still getting updates. It has kept its classic look: a 2D world seen from above, in pixel art. Players from Europe, North America and South America play on many game servers (called **worlds**). Each world is its own separate copy of the game, with its own players, its own economy and its own items.

## Why TibiMarché exists

In Tibia, equipment is everything. To hunt stronger monsters and keep leveling, players are always upgrading their gear, so equipment is constantly being **bought and sold**.

Inside the game, players trade with gold. Alongside that, an **outside market** has grown, where players buy and sell equipment for real money with strangers on forums and social media. That market is **not always safe**: payments go to people nobody knows, items don't always arrive, and there's no one to turn to when something goes wrong.

**That's why we created TibiMarché:** one trusted store, so players can get the equipment they need without depending on strangers.

## Introducing TibiMarché

TibiMarché is an online store for Tibia items. We sell our own items **directly** to players: there is no second person, no auction and no other seller in between. You buy from TibiMarché, and TibiMarché delivers.

The store starts with weapons: the catalog covers **712 weapons**, including swords, axes, clubs, bows, wands and rods.

## How it works

1. **Browse what's available.** The store only lists items we have right now, ready to deliver. Each item shows its picture, name, **server (world)** and **price**. Search by name, or filter by server, PvP type, vocation, level and price.
2. **Choose your currency.** Prices are shown in the currency you pick: CAD, USD, MXN, BRL or EUR, converted at the current exchange rate.
3. **Buy.** Add items to your cart and go to checkout. For each server in your order, type the name of the character that will receive the items. TibiMarché checks that the character **exists and lives on that server**, because Tibia items can't move between servers.
4. **Pay.** Your items are reserved for you while you pay. You have **15 minutes** to pay by card; after that the order expires and the items go back to the store.
5. **Receive it within one hour.** As soon as the payment goes through, the order appears on the team's delivery list and the item is delivered in game to your character. We guarantee delivery **within one hour** of your purchase.
6. **Can't find it? Request it.** If the item you want isn't in the store, request it for your server. When it arrives in the store, we email you.

## Why TibiMarché

- **Direct from the store:** only TibiMarché sells, so you never deal with a stranger.
- **Only what's in stock:** everything you see is ready to deliver.
- **One-hour delivery guarantee.**
- **Your currency:** see prices in the currency that suits you.
- **Secure payment:** card payments are handled by Stripe, and TibiMarché never sees or stores your card details.

---

## About this repository

This repository is the **Android app**. The same store is also built as an ASP.NET Core MVC website ([TibiaMarche_WebApp](https://github.com/bTru625/TibiaMarche_WebApp)). Both apps share **one Firebase project**, so accounts, items, carts, orders and requests are the same on the phone and on the website.

Anything that involves money or must not be changed by a phone (checkout, payments, order status, delivery, maintenance mode) goes through the website's server, which the app calls with the user's Firebase login token. The app reads everything else directly from Firebase.

> School project – DEC in Computer Programming, LaSalle College, Montréal.

## Accounts and roles

TibiMarché is a store, not a marketplace: **only the TibiMarché team sells items**.

| Role | Who | What they can do |
|---|---|---|
| **Buyer** | Anyone who registers | Browse the store, choose a currency, keep a cart, buy and pay, follow their orders, request items |
| **Admin** | Only the TibiMarché team: Jorge, Brett, or someone working for the team | Add, edit, price and remove store items; deliver paid orders; see buyer requests; set the gold rate; run maintenance mode |

- Every account created in the app or on the website is a **buyer**. There's no way to register as an admin or as a seller.
- Admin access is given only by the team, directly in Firebase.
- Buyers can never list or sell items. Every item in the store belongs to TibiMarché.

## Features

### Buyer
- Splash screen, register, login, forgot password (reset email), logout
- **Market:** every available item with picture, name, price and server; search by item name
- **Filters:** server, PvP type, vocation, character level and price range
- **Currency:** CAD, USD, MXN, BRL or EUR, saved on the account
- **Cart:** saved in Firebase, so it's the same on the website and after logging out; sold items are removed automatically
- **Checkout:** one character name per server, checked with TibiaData
- **Payment:** Stripe PaymentSheet (test mode), with a 15-minute timer
- **My orders:** status of every order (waiting for payment, paid, delivered, cancelled or expired, payment problem)
- **Requests:** request an item for a server, see "My requests", cancel a request
- Light / dark display mode

### Admin
- **Home:** paid orders to deliver (oldest first, turns red after one hour), orders that need a refund, open item requests and recently delivered orders, each in its own color
- **Mark delivered:** one tap, after delivering in game
- **Add item:** search the 712-item catalog, choose the server, enter the gold paid; the price is suggested from the gold rate and a profit percentage
- **All items:** edit or remove store items
- **Gold rate:** CAD per 1,000,000 gold, used to price items
- **Maintenance mode:** schedule or start maintenance; buyers see a countdown banner, then a maintenance screen
- Debug builds only: a button that creates 50 random test items

## Tech stack

| | |
|---|---|
| Language | Java 11 |
| IDE | Android Studio |
| SDK | min 24, target 37 |
| Authentication | Firebase Authentication (email and password) |
| Database | Firebase Realtime Database (with offline copy) |
| Payments | Stripe Android SDK (PaymentSheet) |
| Images | Stored in the app (`assets/items/`), shown with Glide |
| Server calls | ASP.NET Core web app (`/api/...`), authenticated with the Firebase ID token |
| Dependencies | Gradle version catalog (`gradle/libs.versions.toml`) |

## Project structure

```
app/src/main/
├── java/com/example/tibimarche/
│   ├── SplashTibia.java, MainActivity.java (login), RegisterActivity.java
│   ├── BuyerHomeActivity.java        Market (store list, search, filters)
│   ├── AccountActivity.java          Account, currency, display mode
│   ├── TibiMarcheApp.java            App start-up (catalog, offline database, maintenance)
│   ├── models/                       Item, Order, Request, User, Buyer, Admin, Server, enums
│   ├── data/                         ItemCatalog (items.json), SessionManager, UserRepository
│   ├── Services/                     Firebase repositories (items, orders, requests, settings),
│   │                                 WebApiClient (calls to the website), GoldCalculator,
│   │                                 ServerList (90 worlds), MaintenanceMonitor, currency
│   └── ui/
│       ├── market/                   Item cards, filter dialog
│       ├── cart/                     Cart screen and cart in Firebase
│       ├── orders/                   Checkout, order + Stripe payment, My orders
│       ├── request/                  Request an item, My requests
│       ├── admin/                    Admin home (deliveries + requests), add/edit items,
│       │                             all items, gold rate, maintenance
│       ├── maintenance/              Countdown banner and maintenance screen
│       └── nav/                      Bottom navigation and menus
├── assets/
│   ├── items.json                    Item catalog (712 weapons)
│   ├── items/                        Item pictures (712 GIFs)
│   ├── effects.json, effects/        Tibia effect animations
└── res/                              Layouts, drawables, strings, themes
```

## Running the project (development team only)

1. Clone the repository and open it in Android Studio.
2. Add **`google-services.json`** to the `app/` folder (Firebase console → Project settings → Your apps → `com.example.tibimarche`).
3. **Run the website** on the same computer (see its README). Checkout, payments, delivery and maintenance go through it. The emulator reaches it at `http://10.0.2.2:5065`. To use another address, add `web.baseUrl=http://...` to `local.properties`.
4. *File → Sync Project with Gradle Files*, then run on an emulator or a phone.
5. To complete a test payment, use Stripe's test card `4242 4242 4242 4242`, any future date and any CVC. The Stripe CLI must be forwarding to the website (see the website README), or the order stays unpaid.

## Firebase

Project id: `tibimarche` (shared with the website).

```
users/{uid}            email, role (BUYER / ADMIN), currency, cart
items/{id}             catalog item + server, price, gold paid, status (Available, In Cart while being paid, Sold, Delivered, ...)
orders/{id}            buyer, items, character per server, total, currency, status, times
requestedItems/{key}   item + server that buyers asked for
requests/{id}          one buyer's request (item key, buyer, email, status)
exchangeRates/latest   currency rates (written by the website)
settings/goldRate      CAD per 1,000,000 gold
maintenance/current    maintenance window (written by the website)
```

Passwords are never stored in the database: Firebase Authentication stores and checks them. The database rules let buyers read and change only their own data; orders, payments and item status are written only by the website's server.

## Team

- **Jorge**
- **Brett**

## Credits

- Item data, pictures and effects come from [TibiaWiki](https://tibia.fandom.com), available under the [CC BY-SA](https://creativecommons.org/licenses/by-sa/3.0/) license.
- Character checks use [TibiaData](https://tibiadata.com); exchange rates come from [Frankfurter](https://frankfurter.dev).
- Tibia is a game by CipSoft GmbH. This is a school project and is not affiliated with CipSoft.

# TibiMarché – Android App

TibiMarché is a store that sells **Tibia** game items for real money. The admin buys items on the in-game market below the average price, lists them in the store with a price in CAD, and delivers each sold item in game **within one hour** of payment.

This repository is the **Android app**. The same project is also built as an ASP.NET Core MVC website (`TibiaMarche_WebApp`). Both apps share **one Firebase project**.

> School project – DEC in Computer Programming, LaSalle College, Montréal.

---

## Features

### Done
- Splash screen → login screen
- Register (buyer accounts only)
- Login with email and password (Firebase Authentication)
- Forgot password (Firebase sends a reset email)
- Logout
- Separate home screens for **Admin** and **Buyer**, based on the user's role
- Weapon catalog: 712 Tibia weapons with name, description, vocations, required level and image, stored inside the app

### Planned
- Admin: create, edit, change the price of and delete store items
- Buyer: store list with search and filters (vocation, level, price) and a currency switch
- Cart and checkout (the buyer types the delivery character at checkout)
- Card payments with Stripe (test mode)
- Five display currencies: CAD, USD, MXN, BRL, EUR
- Buyer item requests (to buy according to demand)

---

## Tech stack

| | |
|---|---|
| Language | Java 11 |
| IDE | Android Studio |
| Min SDK | 24 |
| Authentication | Firebase Authentication (Email/Password) |
| Database | Firebase Realtime Database |
| File storage | Firebase Storage (planned, for item pictures) |
| Images | Glide |
| Dependencies | Gradle version catalog (`gradle/libs.versions.toml`) |

---

## Project structure

```
app/src/main/
├── java/com/example/tibimarche/
│   ├── SplashTibia.java          Splash screen
│   ├── MainActivity.java         Login
│   ├── RegisterActivity.java     Register (buyers only)
│   ├── AdminHomeActivity.java    Admin home
│   ├── BuyerHomeActivity.java    Buyer home
│   ├── models/
│   │   ├── Role.java             ADMIN / BUYER
│   │   ├── User.java             Abstract user (uid, email, role)
│   │   ├── Admin.java
│   │   ├── Buyer.java
│   │   └── Weapon.java           One weapon from the catalog
│   └── data/
│       ├── UserRepository.java   Firebase Auth + Realtime Database for users
│       ├── SessionManager.java   Logged-in user
│       └── WeaponRepository.java Reads assets/weapons.json
├── assets/
│   ├── weapons.json              Weapon catalog (712 weapons)
│   └── weapons/                  Weapon images (712 GIFs)
└── res/
    ├── layout/                   Screens (XML)
    └── drawable/                 Logo, splash and background images
```

---

## Setup

1. **Clone the repository** and open it in Android Studio.
2. **Add `google-services.json`.** Download it from the Firebase console (Project settings → Your apps → Android app `com.example.tibimarche`) and put it in the `app/` folder.
3. **Sync Gradle**: *File → Sync Project with Gradle Files*.
4. **Run** the app on an emulator or a phone.

### Creating an admin account
Admin accounts are never created in the app.
1. Register a normal account in the app.
2. In the Firebase console, open **Realtime Database → users → {uid}**.
3. Change `role` from `BUYER` to `ADMIN`.

---

## Firebase

Project id: `tibimarche` (shared with the website).

### Database structure
```
users
  └── {uid}
        ├── email:     "user@example.com"
        ├── role:      "BUYER"   (or "ADMIN")
        └── createdAt: 1763425000000
```

### Realtime Database rules
```json
{
  "rules": {
    "users": {
      "$uid": {
        ".read": "auth != null && auth.uid === $uid",
        ".write": "auth != null && auth.uid === $uid && !data.exists() && newData.child('role').val() === 'BUYER'"
      }
    }
  }
}
```

The password is never stored in the database: Firebase Authentication stores and checks it.

---

## Weapon catalog

`assets/weapons.json` holds the static data for every weapon. Each weapon looks like this:

```json
{
  "name": "Magic Longsword",
  "description": "(Atk:55, Def:40). It's the magic Cyclopmania Sword.",
  "vocations": ["knight"],
  "level": 140,
  "image": "weapons/magic_longsword.gif"
}
```

- `vocations` lists who can use the weapon: `knight`, `paladin`, `sorcerer`, `druid`, `monk`. A weapon with no vocation requirement lists all five.
- `level` is the required level (0 = none).
- `image` is a path inside `assets/`.

### Using it in code
```java
WeaponRepository weaponRepo = new WeaponRepository(this);

List<Weapon> all      = weaponRepo.getAll();                    // all 712
List<Weapon> forDruid = weaponRepo.filter("druid", 100, null);  // druid, level 100 or less
Weapon chosen         = weaponRepo.findByName("Magic Longsword");

Glide.with(this)
     .load("file:///android_asset/" + chosen.getImage())
     .into(imageView);
```

The catalog is reference data only. Price, stock and world belong to the store item, which is saved in Firebase.

---

## Credits

- Weapon data and images come from [TibiaWiki](https://tibia.fandom.com), the Tibia fan wiki. TibiaWiki content is available under the [CC BY-SA](https://creativecommons.org/licenses/by-sa/3.0/) license.
- Tibia is a game by CipSoft GmbH. This is a school project and is not affiliated with CipSoft.

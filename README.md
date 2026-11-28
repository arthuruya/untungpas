# UntungPas

An offline Android app that calculates the cost of goods manufactured (*Harga Pokok Produksi*, HPP) using full costing, and recommends a selling price, for Indonesian micro, small and medium businesses (UMKM).

The user interface is in Bahasa Indonesia. All data stays on the device.

## Features

- **Production batches** with materials, direct labour and overhead, live totals, and a Draft → Complete (*Lengkap*) workflow
- **Recipes** that prefill a batch
- **Inventory** with minimum-stock warnings; stock is adjusted transactionally when a batch is saved, edited or deleted
- **Reports**: cost breakdown, HPP, selling price and a filterable summary, shareable as PDF or CSV
- **Role-based access** for four roles, enforced in the data and domain layers
- **Activity log**, database **backup and restore**, light/dark mode and three theme colours

## Calculation

| Component | Formula |
|---|---|
| Direct materials (BBB) | Σ quantity × unit price at time of use |
| Direct labour (BTKL) | Σ hours × rate |
| Overhead (BOP) | Σ amounts, or a percentage of BTKL |
| HPP per unit | (BBB + BTKL + BOP) ÷ (units produced − rejects) |
| Selling price | HPP per unit × (1 + markup), rounded up to the product's price step |

Components and HPP per unit are rounded half-up to two decimals. Money is never handled as floating point: calculations use `BigDecimal`, and storage uses scaled integers (see [ADR 0001](docs/adr/0001-angka-sebagai-integer.md)).

Example: a total cost of 250,000 for 100 units with 3 rejects, a 30% markup and a price step of 100 gives an HPP of 2,577.32 per unit and a selling price of 3,400.

## Tech stack

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- Room with KSP, preloaded from a bundled SQLite database
- Minimum SDK 26 (Android 8.0), target and compile SDK 37
- Android Gradle Plugin 9.4.1, Gradle 9.6.0, JDK 25 toolchain

## Getting started

### Requirements

- A recent Android Studio release that supports the versions above
- Android SDK 37
- An emulator or device running Android 8.0 or later
- `sqlite3`, only if you need to rebuild the seed database

### Build and run

```bash
git clone https://github.com/arthuruya/untungpas.git
cd untungpas
./gradlew assembleDebug    # build the debug APK
./gradlew installDebug     # install on a connected device or emulator
```

Or open the folder in Android Studio and press **Run**.

### Demo data

On first launch, choose **Coba data contoh** to explore a fictional bakery. Every demo account uses the password `contoh123`.

| Username | Role | Scope |
|---|---|---|
| `pemilik` | Owner | Everything, including users and backup |
| `operator` | Operator | Batches, material usage, stock, recipes |
| `keuangan` | Finance | Labour, overhead, material prices, reports |
| `manajer` | Manager | Reports, markup and price rounding |

**Mulai usaha saya** deletes all demo data and creates your own owner account.

The full permission matrix is in [docs/KEPUTUSAN.md](docs/KEPUTUSAN.md).

## Testing

```bash
./gradlew testDebugUnitTest          # unit tests: calculation, stock, permissions, reports
./gradlew connectedDebugAndroidTest  # instrumented tests: schema and repositories (needs a device)
```

> Instrumented tests run on the connected device. Use an emulator, not a device holding real business data.

## Project structure

```
app/src/main/java/com/example/hpp/
├── domain/   Pure business rules: calculation, stock, permissions, reports
├── data/     Room entities, DAOs, repositories, session
└── ui/       Compose screens and theme
db/           schema.sql, seed.sql and build.sh
docs/         Decisions, ADRs and guides
```

## Database

`app/src/main/assets/hpp.db` is generated from `db/schema.sql` and `db/seed.sql`:

```bash
db/build.sh
```

The schema must match Room's exported schema in `app/schemas/`. Computed results such as HPP are not stored.

## Security notes

- Passwords are stored as PBKDF2 hashes.
- Backup files are **not encrypted** and contain business data and password hashes. Store them accordingly.
- Demo credentials are public and intended for evaluation only.

## Documentation

All in Bahasa Indonesia.

- [Running the app on your laptop](docs/PANDUAN-JALANKAN.md)
- [Inspecting the database with DB Browser for SQLite](docs/PANDUAN-DB-BROWSER.md)
- [Product decisions](docs/KEPUTUSAN.md)
- [Domain glossary](CONTEXT.md)

## Status

Core features are implemented. The package name is still `com.example.hpp`, and the app is not prepared for Play Store release.

## Licence

No licence has been chosen for the source code. The bundled Plus Jakarta Sans font is distributed under the [SIL Open Font License](docs/lisensi/PlusJakartaSans-OFL.txt).

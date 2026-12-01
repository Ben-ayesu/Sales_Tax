# Sales Tax Calculator

A modern Android & Kotlin Multiplatform utility app for calculating sales tax, planning budgets, building multi-item receipts, and comparing regional tax rates across **Canada** and the **United States**.

## Highlights & Features

- **4-Destination Navigation**:
  - **Calculate**: Live Hero Receipt Card, segmented region switcher (`Custom`, `🇨🇦 Canada`, `🇺🇸 USA`), quick-amount presets, and 1-tap Add to Cart.
  - **Cart**: Persistent multi-item Shopping Cart & Receipt Builder backed by Jetpack DataStore + `kotlinx.serialization`, supporting item names, quantity steppers, `Tax-Exempt` toggles, and **Share / Export Receipt**.
  - **Budget**: Reverse budget planner (*"What max shelf sticker price can I afford?"*) with smart **Deduct Current Cart** support.
  - **Compare**: Side-by-side cross-region tax comparison across Canadian provinces/territories and US states with ranked savings callouts.
- **Smart Progressive-Disclosure Modifiers**:
  - **Discount**: Percentage sale discounts with manufacturer-coupon (*tax before discount*) toggle.
  - **Tip & Split**: Restaurant tip presets (`15%–25%` + custom), pre-tax vs. post-tax tip option, and per-person bill splitting.
  - **Tax Included (Reverse Lookup)**: Extract pre-tax base price and tax paid from a tax-inclusive receipt total.
- **US ZIP-Code Live + Offline Local Tax Engine**:
  - Queries open-source [OpenSalesTax](https://opensalestax.org) (`api.opensalestax.org`) for exact State, County, and City tax jurisdictions by 5-digit ZIP code, cached locally in DataStore, with an instant offline bundled US metro/state fallback and custom `+ Local %` override.
- **Live Camera Price-Tag Scanner**:
  - Built with CameraX + Google ML Kit Text Recognition to detect store shelf tags (`$29.99`) and overlay real-time after-tax prices.
- **Android Home Screen Widget**:
  - Built with Jetpack Glance (Material 3) displaying your pinned region's rate, quick after-tax reference grid (`$10`, `$25`, `$50`, `$100`), and live cart total.

## Tech Stack

- **UI**: Jetpack Compose, Material 3 (Custom Emerald & Slate Fintech Light/Dark theme), Navigation Compose (Type-Safe Routes), Jetpack Glance
- **Architecture**: MVVM + Unidirectional Data Flow (`StateFlow`), Kotlin Multiplatform (`:shared` domain & tax engine)
- **Persistence & Vision**: Jetpack DataStore Preferences, `kotlinx.serialization`, CameraX, ML Kit Text Recognition

## Getting Started

Clone this repository and open it in Android Studio, or run unit tests and assemble the debug APK from the command line:

```bash
./gradlew :shared:desktopTest :app:testDebugUnitTest :app:assembleDebug
```

## License

This project is licensed under the MIT License.

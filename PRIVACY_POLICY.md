# Privacy Policy — Sales Tax Calculator

**Effective Date:** November 30, 2026

Sales Tax Calculator ("the App") is a retail sales tax, budget, and receipt calculator utility. We respect your privacy and collect **no personal information**.

## 1. Information We Do Not Collect
- We do **not** require account registration or sign-in.
- We do **not** collect names, email addresses, phone numbers, precise GPS locations, contacts, or advertising identifiers.
- We do **not** use third-party advertising or behavioral tracking SDKs.

## 2. Camera Permission (Price-Tag Scanner)
- The App requests optional access to your device's camera (`android.permission.CAMERA`) solely when you open the **Price-Tag Scanner** feature.
- Camera frames are processed **locally on your device in real time** using Google ML Kit Text Recognition to detect numeric shelf prices.
- No photos, video frames, or scanned text are ever stored, recorded, or transmitted off your device.

## 3. Local Device Storage
- Shopping cart items, favorite tax regions, and custom tax rate preferences are stored **exclusively on your device** using Android Jetpack DataStore. You can clear this data at any time inside the App or via Android system settings.

## 4. Network Requests (Optional US ZIP-Code Lookup)
- When you enter a 5-digit US ZIP code in the USA tax mode, the App sends only that 5-digit ZIP code over HTTPS to the public [OpenSalesTax API](https://opensalestax.org) (`api.opensalestax.org`) to retrieve publicly available state, county, and municipal sales tax rates. No personal or user-identifying data is included in this request.

## 5. Contact
If you have questions about this Privacy Policy, please open an issue on the project repository: https://github.com/Ben-ayesu/Sales_Tax

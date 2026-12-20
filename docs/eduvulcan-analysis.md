# eduVULCAN analysis

## Supported build
- Package: `pl.edu.vulcan.hebe.ce`, version `26.09.01 (G)` (version code `1037`), ARM64, Android 12L / API 32+, target SDK 36
- Original archive: APKPure XAPK with the base APK plus ARM64, hdpi, English and French splits, SHA-256 `51676ff5b4f52c48fc5d9a8d5888904b83c7f9575d5a2b5e8093e69d34ccad49`.
- `classes.dex` `6c47630a8656be6f5e2a1b17fdc1f1fe3e28632bb3c7bf59759f3d9d00b3dd60`; `classes2.dex` `9075412a8d65396d0e28556affcb21a34fa45289c87ebc9490da62d21b5f499a`.
- `lib/arm64-v8a/libapp.so` (Dart 3.14.0 AOT, snapshot hash `6b959e9909a17b8e29b0663a6d99e646`): original `c64f7c56544fc1f908e21924c6db69b673315a0aeabdaf74892832e05d8bf364`; premium only `b88c0dc720942a5fd024831bb2a700eb9b2a3fbb11267e1adc2adb6b326e24c1`; messages only `7e45e51bdf5b5767b928db4a2a8aa9e22197004faf5ca8fca04005de547be8ae`; both, in either order, `6e108a734c0a783782488a840aca70ef504c4a1a86d5a8d1cbbb89f5ba77f26f`.

## Patches
- **Unlock premium** — unlocks premium features and removes purchase prompts. Selected by default: yes. `PremiumEdits` changes only local entitlement checks.
- **Load messages from the web portal** — loads messages through the web portal so they work without a subscription; requires saving the portal login in the app. Selected by default: yes. Works with or without the premium patch.

## Messages through the web portal
- **Bridge.** Dart sends HTTP through Cronet classes in the app's DEX. `BridgeEdits` wraps the engine returned by `CronetEngine$Builder.build()`, so `MessagesEngine` answers Messages requests in Java and passes every other request on, also in background engines without an Activity.
- **Fail closed.** `MessageEdits` renames `mobile/` to `webmsg/` in the nine Messages and address book paths. If the app falls back to `dart:io`, the server sees an unknown path instead of a mobile Messages request. The other native edits open the local Messages gates only.
- **Session.** The portal session expires overnight and no in-app page can renew it, so `WebSession` logs in again with the saved login. Each account has its own cookies, separate from the app's WebView. A read may be repeated after a renewal; a write only after a redirect, 401 or 403, never after a lost answer.
- **Sync.** `FolderSync` walks the whole web folder and returns only messages that are missing from or differ in the app's own `hebe.db`. The web cursor repeats the last row. The app keeps rows that an answer omits, so a message removed permanently on the web stays in the app.
- **Changes.** Each change is confirmed on the web before it reports success. Importance is a toggle on the web. Lookups cover the newest 500 rows of a folder.
- **Sending.** The app generates new IDs on every retry, so `SendReconciliation` records a fingerprint before the POST and looks the message up in Sent afterwards. An unconfirmed message is never posted again: the same text to the same recipients keeps failing until it appears in Sent.
- **Widget.** `WidgetLifetime` holds the widget broadcast open until the Flutter callback finishes, because Android otherwise evicts the process during a cold start.

| App request | Web request |
| --- | --- |
| GET `messages/{received,sent,deleted}/byBox` | GET `api/{Odebrane,Wyslane,Usuniete}Skrzynka`, then `api/WiadomoscSzczegoly`; Received also `api/WiadomoscOdpowiedzPrzekaz`, Sent also `api/WiadomoscOdbiorcy` |
| GET `addressbook` | GET `api/Pracownicy`, `api/Uczniowie`, `api/Opiekunowie` |
| POST `messages/status` (1 = read) | PUT `api/WiadomoscSzczegoly` |
| POST `messages/statuses` (2 = trash, 3 = delete) | POST `api/MoveTrash`, `api/Delete` |
| POST `messages/importance` | PUT `api/WiadomoscWazna` |
| POST `message/withdrawn` | PUT `api/WiadomoscWycofaj` |
| POST `messages` | POST `api/WiadomoscNowa`, for replies `api/WiadomoscOdpowiedzPrzekaz` |

The app answers `{"Envelope", "Status": {"Code", "Message"}, …}` and wraps request bodies the same way. Status codes 100, 108, 110 and 111 trigger account events and must never be returned. Web writes carry `X-V-RequestVerificationToken` and `X-V-AppGuid` from the `VParam` block of the `/App` page.

## Validation
- Verified: `EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew build generatePatchesList --no-daemon` checks the exact archive, DEX hooks, native edits, unchanged unrelated bytes, both patch orders and rejected inputs. Morphe Desktop patched the complete XAPK with each patch alone and with the default selection, giving the native hashes above.
- Verified on a Samsung Galaxy S25 (API 37, no subscription, Polish) before the final refactoring: all three folders, contacts, composer, attachments, read, star, trash, delete and withdrawal; offline use, account switching, a rejected password and silent renewal after overnight expiry and after a reboot; the Messages widget in the background; no purchase prompts or locks.
- Not verified: the refactored runtime on a device; live sending and replies (synthetic tests only); push delivery and notification links; deletion of the saved login on logout or account removal; 2FA, consent and the portal's proof of work; messages moved on the web between syncs; recipient-side withdrawal; an enabled subscription, other languages, API 32 and a fresh install.

## Testing an update
EDUVULCAN_TEST_ARCHIVE=/absolute/path/to/original.xapk ./gradlew test --rerun-tasks

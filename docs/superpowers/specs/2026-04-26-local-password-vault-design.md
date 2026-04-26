# Local Password Vault Design

## Goal

Build an offline Android password vault in `E:\DAY`. The app supports local accounts, encrypted password records, encrypted files and images attached to records, encrypted cross-device export/import, account switching, and remembered login.

## Platform

- Native Android app.
- Kotlin.
- Jetpack Compose UI.
- Room for local database storage.
- DataStore for small non-sensitive preferences.
- Android Keystore for local remembered-login key wrapping.

## Local Accounts

- The app opens to registration or login unless remembered login can unlock the last selected account.
- Each local account owns an independent vault.
- Account passwords are never stored in plaintext.
- The app supports switching accounts in settings.
- The app supports clearing remembered login in settings.
- Deleting an account deletes all vault metadata, encrypted blobs, remembered-login state, and local account keys.

## Password Records

Each record contains:

- Record ID.
- Title.
- Login account or username.
- URL.
- Notes.
- Current main secret content.
- Attachments.
- Old secret history.
- Created time.
- Updated time.

The current main secret content can be:

- Text.
- Image file.
- Any file.

Files and images must be attached to a password record. The main secret itself may also be a file or image.

## Display Rules

- Text secrets are hidden by default and can be revealed or copied.
- All images are displayed directly wherever their owning section is visible.
- If the main secret is an image, the list screen displays an image thumbnail.
- The detail screen displays the current main image directly.
- Attachment images display directly in the attachment section.
- Old history images display directly when the history section is visible.
- Non-image file secrets show file name, MIME type, and size, and can be opened or saved after decryption.
- Images and files remain encrypted at rest. Display decrypts only inside the app flow.
- Opening, saving, exporting, or sharing a plaintext file outside the app requires explicit user action.

## Deletion Rules

All content can be deleted:

- Whole records.
- Current text secrets.
- Current file or image secrets.
- Attachments.
- Old text history.
- Old file or image history.
- Local accounts and all account data.
- Remembered-login state.

Every delete action requires a second confirmation. Confirmed deletion is permanent. The app does not provide a recycle bin for sensitive data.

Android flash storage cannot guarantee physical byte overwrite. The app uses practical cryptographic deletion: it deletes database rows and encrypted blobs, and when an account is deleted it destroys account-level key material so recovered ciphertext cannot be decrypted.

## Encryption Design

- Account password processing uses Argon2id with a per-account random salt.
- A local authentication verifier is stored as a derived-key verifier, never as the password.
- Each account has an independent vault key.
- Vault metadata, text secrets, notes, file names where sensitive, files, images, attachments, and old history content are encrypted before storage.
- Content encryption uses AES-256-GCM.
- Each encrypted item uses a fresh random nonce.
- Android Keystore is used only to protect remembered-login key material on the current device.
- Cross-device import/export does not depend on Android Keystore.

## Export

- Export creates a custom `.dayvault` file.
- Export requires entering account name and login password.
- The export key is derived from account name, login password, and random export salt using Argon2id.
- The export payload is encrypted with AES-256-GCM.
- The encrypted payload includes records, current secrets, attachments, old history, metadata, and encrypted file bytes.
- Wrong account name, wrong password, or modified export files fail authenticated decryption.

## Import

- Import requires account name and login password.
- The app derives the export key from the entered account name, password, and export salt.
- Successful import creates or updates the matching local account vault.
- Import always merges. It does not delete local data.

## Merge Rules

- Same record ID means the records are the same record.
- If IDs differ but title, URL, and login account are equal, the app treats the records as duplicates.
- For duplicate records, the newer main secret becomes the current main secret.
- The older main secret is written to old secret history.
- The main screen displays only the current main secret.
- Old text, image, and file secrets are available from the detail page.
- Existing old history entries from both sides are merged, sorted by time, and de-duplicated.
- Attachments are merged and de-duplicated by content hash, name, and size.

## Password and Content Format

- Text secret content accepts arbitrary UTF-8 text.
- The app does not restrict letters, numbers, symbols, Chinese characters, whitespace, or multiline content.
- The app does not trim leading or trailing whitespace.
- The app does not enforce password complexity.
- The app applies size limits only to protect local database and file performance.

## Testing Scope

- Register account.
- Login with correct password.
- Reject wrong password.
- Keep accounts isolated.
- Remember login and clear remembered login.
- Switch accounts.
- Encrypt and decrypt text secrets.
- Encrypt and decrypt image and file secrets.
- Display images directly.
- Export with account name and password.
- Import with correct account name and password.
- Reject import with wrong account, wrong password, or modified file.
- Merge duplicate records and create old secret history.
- Delete records, secrets, attachments, history, accounts, and remembered login after second confirmation.

## Build Environment Note

The current machine initially exposes Java 1.7 on PATH and no global Gradle or Android SDK. The project should be opened with Android Studio or built with JDK 17 and an installed Android SDK.

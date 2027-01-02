# Backup formats the Kotlin app must read

Taken from the Flutter sources named under each heading. The code there is the authority.

All use AES-256-GCM (12-byte nonce, 16-byte tag) with an Argon2id key from the passphrase as
UTF-8. Argon2 memory is in KiB, output 32 bytes. Read the cost values from the file.
Base64 is standard, with padding.

## Files, passphrases and restore rules

- Flutter saves both file backups in `<save folder>/Backup` (default `Download/PDF Manager`):
  passwords as `passwords-<milliseconds>.json`, documents and settings as
  `docs-settings-backup-<time>.pwdbak`. Tell them apart by `magic`, never by extension.
- Passphrase length when made: passwords any non-empty, documents 8 or more, Drive 12 or more.
  **Restoring must accept any length.**

## 1. Password backup (`lib/services/password_backup_service.dart`)

One JSON object:

```
magic "PWDBAK", format 1,
kdf {name "argon2id", memory, iterations, parallelism, salt},
cipher "aes-256-gcm", nonce, mac, ciphertext, count, createdAt
```

Written with memory 32768, iterations 3, parallelism 1, salt 16 bytes. Accept memory
8192..262144, iterations 1..10, parallelism 1..4, salt 8..64 bytes; reject the rest before
deriving a key. No additional authenticated data (AAD).

Plaintext: `{"entries":[{keyName, secret, favorite, createdAt, tags?}]}`. Every value is a
string, including `favorite` (`"true"` or `"false"`). `tags` may be missing.

By default new entries and changed ones (`sameNameDiffSecret`, saved as `name (2)`) are
imported, identical ones skipped, and only `sameSecretDiffName` is shown to the user
(`password_restore.dart`).

Restore rules: match by name, then by secret (`fresh`, `sameNameSameSecret`,
`sameNameDiffSecret`, `sameSecretDiffName`). Never overwrite a local row; a taken name
becomes `name (2)`.

## 2. Documents and settings backup (`lib/services/docs_settings_backup_service.dart`)

Same envelope and limits, with magic `DOCSETV1` and `documentCount`, `recentCount` instead of
`count`.

Plaintext: `{"settings":{}, "documents":[], "recents":[]}`.

- `documents`: `DocumentItem.toJson` (`lib/models/document_item_model.dart`). `type` is a
  string such as `DocumentItemType.folder`. Both `sourcePath` and `filePath` are written.
  Dates are ISO-8601, possibly with no time zone (device local time).
- `recents`: `file_path`, `file_name`, `file_size`, `last_accessed`.
- `settings` (`SettingsService.exportBackupMap`): `theme_mode` (`ThemeMode.light` and so on),
  `accent_color` (unsigned 32-bit ARGB, so read it as `Long`), `font_size_adjustment`,
  `max_log_count`, `default_screen_index`, `auto_lock_timeout`, `auto_check_updates`,
  `secure_screen_enabled`.

Values: `default_screen_index` 0 On Phone, 1 My Library, 2 Home; `font_size_adjustment` -7 to 0
(default -4); `auto_lock_timeout` 3 to 30 minutes (default 10); `max_log_count` 50 to 5000.

Only the list and the file locations are saved, not the files. Files in the old app's private
storage cannot be reached by the new app.

A text search found no code that creates a document `encryptedTags` value; it is only copied
and read. Not tested against real data.

## 3. Google Drive backup (`lib/services/cloud_backup_file.dart`)

Binary: one line of JSON ending in `\n`, then ciphertext, then the 16-byte tag.

Header: `{"magic":"PPDFCLOUD","format":1,"memory":49152,"passes":3,"salt":…,"nonce":…}`.
Parallelism is 1. **The AAD is the header bytes including the newline.** Accept memory
8..262144, passes 1..10, header at most 1024 bytes, whole file at most 32 MiB. Passphrases
are at least 12 characters when a backup is made.

Plaintext: JSON with any of `documents`, `passwords`, `signature`, `certificate`, `drawn`,
each base64. `documents` and `passwords` are whole files of formats 2 and 1, made with the
same passphrase. `signature` is a `.p12` still locked with its own password. `drawn` is JSON
`[{id, name, png (base64), created}]` (`lib/services/drawn_signatures.dart`).

### Drive (`cloud_backup_service.dart`, `drive_client.dart`, `google_drive_auth.dart`)

- Scope `https://www.googleapis.com/auth/drive.appdata`, space `appDataFolder`.
- Name: `<package>~<UTC time>~<device model>~<device id>.ppdfbak`.
- The time field is ISO-8601 UTC with `-` and `:` removed. Parse it; do not assume how many
  digits the fraction has.
- Older names have fewer than four `~` parts (no device). List and restore them as from an
  unknown device, and never delete them.
- The old package is `com.passwordpdf.passwordpdf_manager`. List both its files and the new
  app's, and order them by the time field, not the whole name.
- Keep the newest 3 of this phone's own backups. Never delete the old app's. An upload that left
  out an unreadable password deletes none, as an older backup may hold that password.
- Check each upload by downloading it and comparing the bytes.

### Google Cloud setup

**Decided 2027-01-02:** PaperVault has its own project, `papervault-app`. Drive's hidden folder
belongs to the project that wrote it, so the old app's Drive backups cannot be seen: data moves
by exporting the local backup files (passwords; documents and settings) and the certificate from
the old app. Drawn signatures are only in Drive backups, so they do not move. PaperVault's own
Drive backup keeps this format and lists only its own files. Ignore the old package name below
and "the same project".

Make an Android OAuth client in the **same Google Cloud project** as the Flutter app, with
the new application ID and SHA-1
`2C:69:F0:BA:8B:93:06:C5:1D:0F:0E:2A:66:DE:33:8F:E7:3C:83:17`. Confirm with a real restore
that the new app sees the old app's hidden folder.

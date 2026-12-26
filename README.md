<h1><img src=".github/images/logo.png" width="56" align="center" alt=""> Banyan</h1>

Your family tree, friend groups and birthdays in one Android app. Everything stays on your phone.

https://github.com/user-attachments/assets/a13a1c57-fc02-4bb8-92aa-856b826711e6

## What it does

- **Tree.** Your family on one page you can pan, zoom and fold. Drag two people together to link them.
- **Groups.** School, work, the climbing lot: each is a circle, and people in two of them sit where the circles overlap.
- **Organisations.** A company with its departments, teams and roles, as deep as you like, and who reports to whom.
- **Dates.** Birthdays, anniversaries and your own dates, with reminders. They can also go into your phone's calendar.
- **Keep in touch.** Log a call or a visit, set how often you want to talk, and Banyan tells you when it's been too long.
- **Widgets.** A calendar, what's coming up, and who is due a call.
- **Backup.** One file, with a password if you want one, saved wherever your phone can put files.
- **Other apps.** Links with your phone contacts, imports and exports GEDCOM family trees, and exports contacts and a spreadsheet.

## Install

Banyan needs Android 10 or newer. Download the `.apk` from [Releases](https://github.com/Advaith-Srinivas05/Banyan/releases) and open it. Android asks once for permission to install apps from your browser or file manager.

There are no automatic updates. A newer `.apk` installs over the old one and keeps your data.

## Privacy

- Banyan has no account, ads, analytics or tracking. Its developer never receives your data.
- Names, dates, notes and history are kept in an encrypted database on your phone. The key is held by Android's Keystore and can't be copied off the phone.
- Photos are kept in Banyan's private storage, which other apps can't open. Banyan doesn't encrypt them itself.
- Contacts, calendars, the call log and texts are each off until you turn them on, and Banyan asks for a permission only then. It never reads what a text says, only who it was with and when.
- With contacts on, Banyan can also change linked contacts. With "Add dates to a calendar" on, it writes birthdays and other dates there. Your phone may sync both to the account they belong to.
- Banyan doesn't have the internet permission, so it can't go online.
- A backup without a password can be read by anyone who has the file. Files exported for other apps are never encrypted.
- Uninstalling Banyan deletes its data from the phone. Backups, and dates added to a calendar, stay where you put them.

The [privacy policy](PRIVACY.md) goes through each kind of data. Questions about privacy can go in an [issue](https://github.com/Advaith-Srinivas05/Banyan/issues). Please don't put personal details in it, as issues are public.

## Building

You need JDK 21 and the Android SDK (compileSdk 37.2).

```sh
./gradlew assembleFossDebug     # debug APK
./gradlew testFossDebugUnitTest # unit and Robolectric tests
./gradlew ktlintFormat          # fix formatting
```

There are two flavors. `foss` is the one on GitHub. `play` is for Google Play, and leaves out reading the call log and texts, which Google restricts.

## Contributing

Open pull requests against `dev`. `release` holds released code, and tagging `vX.Y.Z` on it builds a signed APK and drafts a release with it.

## License

[MIT](LICENSE)

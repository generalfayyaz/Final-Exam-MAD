SpendWise Android Studio project

OPEN:
1. Extract this ZIP to a folder.
2. Open Android Studio.
3. Choose File > Open and select the SpendWise_Android_Studio folder (the one containing settings.gradle.kts).
4. Allow Gradle sync and install any requested Android SDK Platform 35 / Build Tools.
5. Run the app on an emulator or Android device.

PACKAGE: com.example.spend_wise
LANGUAGE: Java
MIN SDK: 23

IMPORTANT:
This is a standalone UI project made from the supplied Person 2 ZIP. The supplied ExpenseRepositoryProvider intentionally returns a "not connected" placeholder because the original ZIP says Person 3's database has not yet been integrated. Therefore the app opens and the screens can be navigated, but Add/Edit/Delete and budget persistence will report that the database is not connected until the real database repository is connected.

The standalone dashboard has a demo logout message because the supplied files do not include the original login/session code.

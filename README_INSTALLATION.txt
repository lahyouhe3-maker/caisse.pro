CAISSE PRO - PROJET ANDROID STUDIO POUR CITAQ H10 (RK3368 / ANDROID 5.1)
=======================================================================

1. Decompressez ce dossier sur votre PC Windows.
2. Copiez votre fichier "caisse_android_pos_android5.html" dans :
   app/src/main/assets/caisse.html
   (Remplacez le fichier caisse.html de test deja present.)
3. Ouvrez ce dossier dans Android Studio (File > Open).
4. Attendez la synchronisation Gradle, puis cliquez sur :
   Build > Build Bundle(s) / APK(s) > Build APK(s)
5. Recuperez le fichier genere dans :
   app/build/outputs/apk/debug/app-debug.apk
6. Copiez app-debug.apk sur votre cle USB et installez-le sur la caisse.

Note technique :
- Le pilote CitaqPrinter.java ecrit directement sur /dev/ttyS1 (115200 baud) en ESC/POS.
- MainActivity.java intercepte automatiquement window.print() dans Caisse Pro.

# Privacy Guardian keeps no reflection-based code; the default Android rules are enough.
# WorkManager workers are created by class name.
-keep class com.vermaakv.privacyguardian.work.** extends androidx.work.ListenableWorker { *; }

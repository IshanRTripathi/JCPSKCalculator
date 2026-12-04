package com.ishanrtripathi.jcpskcalculator;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Self-hosted update channel for APKs installed outside Google Play.
 *
 * On every app open it reads version.json from the latest GitHub release, compares it with the
 * running build and, if a newer release exists, asks the user to update. The APK is downloaded
 * with DownloadManager and handed to the system installer, which still requires the user to
 * confirm. Installs from Google Play are skipped because Play In-App Updates handles those.
 */
public class SelfUpdateManager {

    static final String VERSION_URL =
            "https://github.com/IshanRTripathi/JCPSKCalculator/releases/latest/download/version.json";

    private static final String PLAY_STORE_PACKAGE = "com.android.vending";
    private static final String PREFS_NAME = "jcpsk_self_update";
    private static final String KEY_SKIPPED_CODE = "skipped_version_code";
    private static final String KEY_SKIP_COUNT = "skipped_release_count";
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 5000;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Attached to the activity only to show dialogs; never held beyond a single check. */
    private final android.app.Activity activity;

    private static class RemoteVersion {
        int versionCode;
        String versionName;
        String apkUrl;
        String releaseNotes;
    }

    public SelfUpdateManager(android.app.Activity activity) {
        this.activity = activity;
        this.appContext = activity.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Starts the background version check. Safe to call on every app open. */
    public void check() {
        if (isInstalledFromPlay()) {
            return;
        }
        new Thread(() -> {
            try {
                RemoteVersion remote = fetchRemoteVersion();
                mainHandler.post(() -> onRemoteVersion(remote));
            } catch (Exception ignored) {
                // Offline or GitHub unreachable: stay silent and try again next launch.
            }
        }, "self-update-check").start();
    }

    private boolean isInstalledFromPlay() {
        String installer = appContext.getPackageManager().getInstallerPackageName(appContext.getPackageName());
        return PLAY_STORE_PACKAGE.equals(installer);
    }

    private RemoteVersion fetchRemoteVersion() throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(VERSION_URL).openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            JSONObject json = new JSONObject(body.toString());
            RemoteVersion remote = new RemoteVersion();
            remote.versionCode = json.getInt("versionCode");
            remote.versionName = json.getString("versionName");
            remote.apkUrl = json.getString("apkUrl");
            remote.releaseNotes = json.optString("releaseNotes", "");
            return remote;
        } finally {
            connection.disconnect();
        }
    }

    private void onRemoteVersion(RemoteVersion remote) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (remote.versionCode <= BuildConfig.VERSION_CODE) {
            // Already up to date: forget any previous skips.
            prefs.edit().remove(KEY_SKIPPED_CODE).remove(KEY_SKIP_COUNT).apply();
            return;
        }

        int skipped = prefs.getInt(KEY_SKIP_COUNT, 0);
        UpdatePolicy.Decision decision = UpdatePolicy.decide(
                BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME,
                remote.versionCode, remote.versionName, skipped);
        if (decision == UpdatePolicy.Decision.NONE) {
            return;
        }
        showUpdateDialog(remote, decision == UpdatePolicy.Decision.MANDATORY);
    }

    private void showUpdateDialog(final RemoteVersion remote, final boolean mandatory) {
        String message = remote.releaseNotes.isEmpty()
                ? "A new version is available. Update to keep using the app."
                : remote.releaseNotes;

        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle("Update available: v" + remote.versionName)
                .setMessage(message)
                .setCancelable(!mandatory)
                .setPositiveButton("Update now", (dialog, which) -> startDownload(remote));

        if (mandatory) {
            builder.setNegativeButton("Exit app", (dialog, which) -> activity.finishAffinity());
        } else {
            builder.setNegativeButton("Later", (dialog, which) -> recordSkip(remote.versionCode));
            builder.setOnCancelListener(dialog -> recordSkip(remote.versionCode));
        }
        builder.show();
    }

    /** Counts each distinct skipped release once, so re-opening the app does not inflate the count. */
    private void recordSkip(int remoteCode) {
        if (prefs.getInt(KEY_SKIPPED_CODE, -1) == remoteCode) {
            return;
        }
        prefs.edit()
                .putInt(KEY_SKIPPED_CODE, remoteCode)
                .putInt(KEY_SKIP_COUNT, prefs.getInt(KEY_SKIP_COUNT, 0) + 1)
                .apply();
    }

    private void startDownload(final RemoteVersion remote) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !appContext.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(appContext,
                    "Allow installs from Sheet Calculator, then open the app again to update.",
                    Toast.LENGTH_LONG).show();
            Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + appContext.getPackageName()));
            settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            appContext.startActivity(settings);
            return;
        }

        final String fileName = "SheetCalculator-" + remote.versionName + ".apk";
        final File apkFile = new File(appContext.getExternalFilesDir(null), fileName);
        if (apkFile.exists()) {
            apkFile.delete();
        }

        final DownloadManager downloadManager =
                (DownloadManager) appContext.getSystemService(Context.DOWNLOAD_SERVICE);
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(remote.apkUrl))
                .setTitle("Sheet Calculator update")
                .setDescription("Downloading v" + remote.versionName)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setMimeType("application/vnd.android.package-archive")
                .setDestinationInExternalFilesDir(appContext, null, fileName);
        final long downloadId = downloadManager.enqueue(request);

        final BroadcastReceiver[] holder = new BroadcastReceiver[1];
        holder[0] = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                long completedId = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                if (completedId != downloadId) {
                    return;
                }
                appContext.unregisterReceiver(holder[0]);
                if (isDownloadSuccessful(downloadManager, downloadId)) {
                    installApk(apkFile);
                } else {
                    Toast.makeText(appContext, "Update download failed. Try again later.", Toast.LENGTH_LONG).show();
                }
            }
        };
        ContextCompat.registerReceiver(
                appContext,
                holder[0],
                new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED);

        Toast.makeText(appContext, "Downloading update…", Toast.LENGTH_SHORT).show();
    }

    private boolean isDownloadSuccessful(DownloadManager downloadManager, long downloadId) {
        Cursor cursor = downloadManager.query(new DownloadManager.Query().setFilterById(downloadId));
        try {
            if (cursor != null && cursor.moveToFirst()) {
                int status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                return status == DownloadManager.STATUS_SUCCESSFUL;
            }
            return false;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private void installApk(File apkFile) {
        Uri apkUri = FileProvider.getUriForFile(
                appContext, appContext.getPackageName() + ".fileprovider", apkFile);
        Intent install = new Intent(Intent.ACTION_VIEW);
        install.setDataAndType(apkUri, "application/vnd.android.package-archive");
        install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        appContext.startActivity(install);
    }
}

package com.ishanrtripathi.jcpskcalculator;

import android.app.Activity;
import android.content.Intent;
import android.content.IntentSender;
import com.google.android.material.snackbar.Snackbar;
import android.view.View;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.InstallState;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;

/**
 * Manages Google Play In-App Updates supporting both:
 * - IMMEDIATE (mandatory / blocking) updates when updatePriority >= IMMEDIATE_PRIORITY_THRESHOLD
 *   or stalenessDays >= IMMEDIATE_STALENESS_DAYS.
 * - FLEXIBLE (optional background download) updates otherwise, prompting the user to restart once downloaded.
 */
public class PlayUpdateManager {

    public static final int REQUEST_CODE_UPDATE = 9001;
    public static final int IMMEDIATE_PRIORITY_THRESHOLD = 4;
    public static final int IMMEDIATE_STALENESS_DAYS = 7;

    private final Activity activity;
    private final View snackbarAnchor;
    private final AppUpdateManager appUpdateManager;
    private boolean activeUpdateIsImmediate = false;

    private final InstallStateUpdatedListener installStateListener = new InstallStateUpdatedListener() {
        @Override
        public void onStateUpdate(InstallState state) {
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                showRestartToInstallSnackbar();
            }
        }
    };

    public PlayUpdateManager(Activity activity, View snackbarAnchor) {
        this.activity = activity;
        this.snackbarAnchor = snackbarAnchor;
        this.appUpdateManager = AppUpdateManagerFactory.create(activity);
    }

    /**
     * Pure policy helper: decides whether an available Play Store update should be enforced
     * as IMMEDIATE (mandatory blocking) or FLEXIBLE (optional background download).
     */
    public static boolean shouldForceImmediate(int updatePriority, Integer stalenessDays) {
        if (updatePriority >= IMMEDIATE_PRIORITY_THRESHOLD) {
            return true;
        }
        return stalenessDays != null && stalenessDays >= IMMEDIATE_STALENESS_DAYS;
    }

    public void checkForUpdate() {
        appUpdateManager.registerListener(installStateListener);
        appUpdateManager.getAppUpdateInfo().addOnSuccessListener(new OnSuccessListener<AppUpdateInfo>() {
            @Override
            public void onSuccess(AppUpdateInfo info) {
                if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) {
                    return;
                }
                boolean forceImmediate = shouldForceImmediate(
                        info.updatePriority(),
                        info.clientVersionStalenessDays()
                );

                if (forceImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                    startUpdateFlow(info, AppUpdateType.IMMEDIATE);
                } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                    startUpdateFlow(info, AppUpdateType.FLEXIBLE);
                } else if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                    startUpdateFlow(info, AppUpdateType.IMMEDIATE);
                }
            }
        });
    }

    public void onResume() {
        appUpdateManager.getAppUpdateInfo().addOnSuccessListener(new OnSuccessListener<AppUpdateInfo>() {
            @Override
            public void onSuccess(AppUpdateInfo info) {
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    showRestartToInstallSnackbar();
                    return;
                }
                if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                    startUpdateFlow(info, AppUpdateType.IMMEDIATE);
                }
            }
        });
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQUEST_CODE_UPDATE && activeUpdateIsImmediate && resultCode != Activity.RESULT_OK) {
            // User cancelled a mandatory IMMEDIATE update — close the app so the update is enforced.
            activity.finish();
        }
    }

    public void onDestroy() {
        appUpdateManager.unregisterListener(installStateListener);
    }

    private void startUpdateFlow(AppUpdateInfo info, int updateType) {
        activeUpdateIsImmediate = (updateType == AppUpdateType.IMMEDIATE);
        try {
            appUpdateManager.startUpdateFlowForResult(
                    info,
                    updateType,
                    activity,
                    REQUEST_CODE_UPDATE
            );
        } catch (IntentSender.SendIntentException ignored) {
        }
    }

    private void showRestartToInstallSnackbar() {
        if (snackbarAnchor == null) {
            return;
        }
        Snackbar snackbar = Snackbar.make(
                snackbarAnchor,
                "Update downloaded. Restart to install.",
                Snackbar.LENGTH_INDEFINITE
        );
        snackbar.setAction("RESTART", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                appUpdateManager.completeUpdate();
            }
        });
        snackbar.show();
    }
}

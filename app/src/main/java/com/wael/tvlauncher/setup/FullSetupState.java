package com.wael.tvlauncher.setup;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.provider.Settings;

import java.io.File;

/**
 * Evaluates current Android TV system status for SetupActivity and MainActivity:
 * whether this app is the default Home launcher, Dream screensaver, and holds required permissions.
 */
public final class FullSetupState {

    public static final String DREAM_COMPONENT =
            "com.wael.tvlauncher/com.wael.tvlauncher.screensaver.ScreensaverDreamService";
    public static final String ACCESSIBILITY_COMPONENT =
            "com.wael.tvlauncher/com.wael.tvlauncher.setup.HomeButtonService";

    public final boolean isHomeDefault;
    public final String currentHomePackage;
    public final boolean isDreamActive;
    public final boolean hasWriteSecureSettings;
    public final boolean hasOverlayPermission;
    public final boolean isAccessibilityActive;
    public final boolean setupMarkedDone;

    public FullSetupState(
            boolean isHomeDefault,
            String currentHomePackage,
            boolean isDreamActive,
            boolean hasWriteSecureSettings,
            boolean hasOverlayPermission,
            boolean setupMarkedDone) {
        this(isHomeDefault, currentHomePackage, isDreamActive, hasWriteSecureSettings, hasOverlayPermission, false, setupMarkedDone);
    }

    public FullSetupState(
            boolean isHomeDefault,
            String currentHomePackage,
            boolean isDreamActive,
            boolean hasWriteSecureSettings,
            boolean hasOverlayPermission,
            boolean isAccessibilityActive,
            boolean setupMarkedDone) {
        this.isHomeDefault = isHomeDefault;
        this.currentHomePackage = currentHomePackage != null ? currentHomePackage : "";
        this.isDreamActive = isDreamActive;
        this.hasWriteSecureSettings = hasWriteSecureSettings;
        this.hasOverlayPermission = hasOverlayPermission;
        this.isAccessibilityActive = isAccessibilityActive;
        this.setupMarkedDone = setupMarkedDone;
    }

    public static FullSetupState inspect(Context context) {
        String pkg = context.getPackageName();
        String homePkg = "";
        boolean isDefault = false;
        try {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = context.getPackageManager()
                    .resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri != null && ri.activityInfo != null && ri.activityInfo.packageName != null) {
                homePkg = ri.activityInfo.packageName;
                isDefault = pkg.equals(homePkg);
            }
        } catch (Throwable ignored) {
        }

        boolean writeSecure = false;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                writeSecure = context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                        == PackageManager.PERMISSION_GRANTED;
            } else {
                writeSecure = true;
            }
        } catch (Throwable ignored) {
        }

        boolean overlay = true;
        try {
            overlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context);
        } catch (Throwable ignored) {
        }

        boolean dreamActive = false;
        try {
            String dreamComp = Settings.Secure.getString(
                    context.getContentResolver(), "screensaver_components");
            if (dreamComp != null) {
                dreamActive = dreamComp.contains(pkg) || DREAM_COMPONENT.equals(dreamComp);
            }
        } catch (Throwable ignored) {
        }

        boolean accessibilityActive = isAccessibilityServiceEnabled(context);

        boolean done = false;
        try {
            done = new File(context.getFilesDir(), "home-switch.json").exists();
        } catch (Throwable ignored) {
        }

        return new FullSetupState(isDefault, homePkg, dreamActive, writeSecure, overlay, accessibilityActive, done);
    }

    public static boolean isAccessibilityServiceEnabled(Context context) {
        try {
            int enabled = Settings.Secure.getInt(
                    context.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0);
            if (enabled != 1) return false;
            String list = Settings.Secure.getString(
                    context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (list == null || list.isEmpty()) return false;
            return list.contains(ACCESSIBILITY_COMPONENT)
                    || list.contains("com.wael.tvlauncher/.setup.HomeButtonService");
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Returns package names of other enabled Accessibility services (excluding this launcher). */
    public static java.util.List<String> getOtherEnabledAccessibilityPackages(Context context) {
        java.util.List<String> others = new java.util.ArrayList<>();
        try {
            int enabled = Settings.Secure.getInt(
                    context.getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 0);
            if (enabled != 1) return others;
            String list = Settings.Secure.getString(
                    context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (list == null || list.isEmpty()) return others;
            String myPkg = context.getPackageName();
            java.util.Set<String> seen = new java.util.LinkedHashSet<>();
            for (String item : list.split(":")) {
                String trimmed = item.trim();
                if (trimmed.isEmpty() || "null".equals(trimmed)) continue;
                int slash = trimmed.indexOf('/');
                String otherPkg = slash > 0 ? trimmed.substring(0, slash) : trimmed;
                if (!otherPkg.isEmpty() && !otherPkg.equals(myPkg) && seen.add(otherPkg)) {
                    others.add(otherPkg);
                }
            }
        } catch (Throwable ignored) {
        }
        return others;
    }

    public static boolean isDefaultHome(Context context) {
        try {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = context.getPackageManager()
                    .resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
            return ri != null && ri.activityInfo != null
                    && context.getPackageName().equals(ri.activityInfo.packageName);
        } catch (Throwable ignored) {
            return false;
        }
    }
}

package com.android.server.wm.sandbox.isolation;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManagerInternal;
import android.os.Process;
import android.text.TextUtils;
import android.util.Slog;

import com.android.server.LocalServices;
import com.android.server.wm.AppLockService;

import java.util.List;
import java.util.Set;

public class SandboxIsolationService {
    private static final String TAG = "AxSandbox.Isolation";

    public static final Set<String> ISOLATION_BLACKLISTED_PACKAGES = Set.of(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.launcher3",
            "dev.launcher.expressive.l3",
            "com.google.android.apps.nexuslauncher",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.android.vending",
            "com.android.providers.settings",
            "com.android.providers.telephony",
            "com.android.providers.media",
            "com.android.providers.contacts",
            "com.google.android.ims",
            "com.google.android.apps.scone",
            AppLockService.SANDBOX_PACKAGE,
            AppLockService.APPLOCKER_PACKAGE
    );

    private static volatile SandboxIsolationService sInstance;

    public static SandboxIsolationService getInstance() {
        return sInstance;
    }

    private final Context mContext;
    private final SandboxIsolationRepository mRepository;

    public SandboxIsolationService(SandboxIsolationRepository repository) {
        this(null, repository);
    }

    public SandboxIsolationService(Context context, SandboxIsolationRepository repository) {
        mContext = context;
        mRepository = repository;
        sInstance = this;
    }

    public static boolean isBlacklistedPackage(String packageName) {
        return TextUtils.isEmpty(packageName)
                || AppLockService.BLACKLISTED_PACKAGES.contains(packageName)
                || ISOLATION_BLACKLISTED_PACKAGES.contains(packageName);
    }

    public boolean isPackageIsolatable(String packageName, int userId) {
        if (isBlacklistedPackage(packageName)) {
            return false;
        }
        PackageManagerInternal pmi = LocalServices.getService(PackageManagerInternal.class);
        if (pmi != null) {
            ApplicationInfo ai = pmi.getApplicationInfo(
                    packageName, 0 /* flags */, Process.SYSTEM_UID, userId);
            if (ai != null) {
                if (!UserHandleIsApp(ai.uid)
                        || (ai.flags & ApplicationInfo.FLAG_PERSISTENT) != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean UserHandleIsApp(int uid) {
        if (uid <= 0) return false;
        int appId = uid % 100000;
        return appId >= Process.FIRST_APPLICATION_UID && appId <= Process.LAST_APPLICATION_UID;
    }

    public boolean isPackageSandboxed(String packageName, int userId) {
        if (isBlacklistedPackage(packageName)) {
            return false;
        }
        return mRepository.isPackageSandboxed(packageName, userId);
    }

    public void addSandboxedPackage(String packageName, int userId) {
        if (!isPackageIsolatable(packageName, userId)) {
            Slog.w(TAG, "Refusing to isolate protected system package: " + packageName);
            return;
        }
        mRepository.setPackageSandboxed(packageName, true, userId);
    }

    public void removeSandboxedPackage(String packageName, int userId) {
        mRepository.setPackageSandboxed(packageName, false, userId);
    }

    public List<String> getSandboxedPackages(int userId) {
        return mRepository.getSandboxedPackages(userId);
    }

    public boolean isPackageDetached(String packageName, int userId) {
        if (isBlacklistedPackage(packageName)) {
            return false;
        }
        return mRepository.isPackageDetached(packageName, userId);
    }

    public void setPackageDetached(String packageName, boolean detached, int userId) {
        if (detached && !isPackageIsolatable(packageName, userId)) {
            Slog.w(TAG, "Refusing to detach protected system package: " + packageName);
            return;
        }
        mRepository.setPackageDetached(packageName, detached, userId);
    }

    public List<String> getDetachedPackages(int userId) {
        return mRepository.getDetachedPackages(userId);
    }

    public void setRestrictedGids(String packageName, int[] gids, int userId) {
        if (gids != null && gids.length > 0 && !isPackageIsolatable(packageName, userId)) {
            Slog.w(TAG, "Refusing to restrict GIDs on protected package: " + packageName);
            return;
        }
        mRepository.setRestrictedGids(packageName, gids, userId);
    }

    public int[] getRestrictedGids(String packageName, int userId) {
        if (isBlacklistedPackage(packageName)) {
            return null;
        }
        return mRepository.getRestrictedGids(packageName, userId);
    }

    public boolean isSandboxDataIsolationEnabled(String packageName, int userId) {
        if (isBlacklistedPackage(packageName)) {
            return false;
        }
        return mRepository.isDataIsolationEnabled(packageName, userId);
    }

    public void setSandboxDataIsolationEnabled(String packageName, boolean enabled, int userId) {
        if (enabled && !isPackageIsolatable(packageName, userId)) {
            Slog.w(TAG, "Refusing data isolation on protected package: " + packageName);
            return;
        }
        mRepository.setDataIsolationEnabled(packageName, enabled, userId);
    }

    public boolean isDevOptionsHidden(String packageName, int userId) {
        return mRepository.isDevOptionsHidden(packageName, userId);
    }

    public void setDevOptionsHidden(String packageName, boolean hidden, int userId) {
        mRepository.setDevOptionsHidden(packageName, hidden, userId);
    }

    public List<String> getDevOptionsHiddenPackages(int userId) {
        return mRepository.getDevOptionsHiddenPackages(userId);
    }
}

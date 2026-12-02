package com.android.server.wm.sandbox.apphide;

import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.util.Slog;

import com.android.internal.app.HiddenNotificationInfo;
import com.android.internal.app.IHiddenNotificationListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

public class HiddenNotificationController {
    private static final String TAG = "AxSandbox.Notif";

    private final RemoteCallbackList<IHiddenNotificationListener> mListeners = new RemoteCallbackList<>();
    private final Map<String, HiddenNotificationInfo> mHiddenNotifications = new HashMap<>();

    private Function<String, Boolean> mIsPackageHidden;
    private BiFunction<String, Integer, Boolean> mIsPackageHiddenForUser;

    public HiddenNotificationController() {
    }

    public void setPackageHiddenChecker(Function<String, Boolean> checker) {
        mIsPackageHidden = checker;
        mIsPackageHiddenForUser = null;
    }

    public void setPackageHiddenChecker(BiFunction<String, Integer, Boolean> checker) {
        mIsPackageHiddenForUser = checker;
        mIsPackageHidden = null;
    }

    public void registerListener(IHiddenNotificationListener listener) {
        if (listener != null) {
            mListeners.register(listener);
        }
    }

    public void unregisterListener(IHiddenNotificationListener listener) {
        if (listener != null) {
            mListeners.unregister(listener);
        }
    }

    public List<HiddenNotificationInfo> getHiddenNotifications() {
        synchronized (mHiddenNotifications) {
            return new ArrayList<>(mHiddenNotifications.values());
        }
    }

    private boolean isPackageHidden(String packageName, int userId) {
        BiFunction<String, Integer, Boolean> userChecker = mIsPackageHiddenForUser;
        if (userChecker != null) {
            return Boolean.TRUE.equals(userChecker.apply(packageName, userId));
        }
        Function<String, Boolean> legacyChecker = mIsPackageHidden;
        if (legacyChecker != null) {
            return Boolean.TRUE.equals(legacyChecker.apply(packageName));
        }
        return true;
    }

    public void onHiddenNotificationPosted(HiddenNotificationInfo info) {
        if (info == null) return;

        if (!isPackageHidden(info.packageName, info.userId)) {
            Slog.w(TAG, "Rejecting notification from non-hidden package: " + info.packageName
                    + " (user " + info.userId + ")");
            return;
        }

        synchronized (mHiddenNotifications) {
            mHiddenNotifications.put(info.key, info);
        }

        synchronized (mListeners) {
            int count = mListeners.beginBroadcast();
            try {
                for (int i = 0; i < count; i++) {
                    try {
                        mListeners.getBroadcastItem(i).onHiddenNotificationPosted(info);
                    } catch (RemoteException e) {
                        Slog.w(TAG, "Failed to notify hidden notification listener", e);
                    }
                }
            } finally {
                mListeners.finishBroadcast();
            }
        }
    }

    public void onHiddenNotificationRemoved(String key) {
        if (key == null) return;

        synchronized (mHiddenNotifications) {
            mHiddenNotifications.remove(key);
        }

        synchronized (mListeners) {
            int count = mListeners.beginBroadcast();
            try {
                for (int i = 0; i < count; i++) {
                    try {
                        mListeners.getBroadcastItem(i).onHiddenNotificationRemoved(key);
                    } catch (RemoteException e) {
                        Slog.w(TAG, "Failed to notify hidden notification listener", e);
                    }
                }
            } finally {
                mListeners.finishBroadcast();
            }
        }
    }

    public void clearNotificationsForPackage(String packageName) {
        if (packageName == null) return;

        List<String> keysToRemove = new ArrayList<>();
        synchronized (mHiddenNotifications) {
            for (Map.Entry<String, HiddenNotificationInfo> entry : mHiddenNotifications.entrySet()) {
                if (packageName.equals(entry.getValue().packageName)) {
                    keysToRemove.add(entry.getKey());
                }
            }
        }

        for (String key : keysToRemove) {
            onHiddenNotificationRemoved(key);
        }
    }

    public void clearNotificationsForPackage(String packageName, int userId) {
        if (packageName == null) return;

        List<String> keysToRemove = new ArrayList<>();
        synchronized (mHiddenNotifications) {
            for (Map.Entry<String, HiddenNotificationInfo> entry : mHiddenNotifications.entrySet()) {
                HiddenNotificationInfo info = entry.getValue();
                if (packageName.equals(info.packageName) && info.userId == userId) {
                    keysToRemove.add(entry.getKey());
                }
            }
        }

        for (String key : keysToRemove) {
            onHiddenNotificationRemoved(key);
        }
    }
}

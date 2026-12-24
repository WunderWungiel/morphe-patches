package io.github.wunderwungiel.patches.niagara.runtime;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.util.Log;

import java.lang.ref.WeakReference;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import rikka.shizuku.Shizuku;

/**
 * Makes One UI's closing animation end at the app's icon in Niagara.
 *
 * <p>One UI tells Niagara which app is closing but ignores the icon position it gets back. It does obey its list
 * of status bar chips, which gives a position per app. After a return to the home screen this collects the
 * positions of the visible icons and, if they changed, has {@link ChipListService} send them as that list.
 * Without Shizuku nothing changes. All methods run on the main thread unless noted.
 */
public final class CloseToIcon {
    static final String ONE_UI_HOME = "com.sec.android.app.launcher";
    private static final String TAG = "NiagaraCloseToIcon";
    private static final String PREFERENCES = "wunder_close_to_icon";
    private static final String ASKED = "asked_for_shizuku";
    /** Lets the home screen settle after it gains focus. */
    private static final long SETTLE_MS = 500;
    /** Gives up on Shizuku starting the service. */
    private static final long SERVICE_TIMEOUT_MS = 10_000;

    /** Each attempt starts a process, so give up when One UI keeps refusing. */
    private static final int MAX_FAILURES = 3;

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static WeakReference<Activity> home = new WeakReference<>(null);
    /** True from a return home until the positions are read. Niagara then shows the list from the top. */
    private static boolean returned = true;
    private static boolean sending;
    private static int failures;
    /** Belongs to the One UI Home process, so a different one means that it restarted and lost the list. */
    private static IBinder oneUi;
    private static IBinder sentTo;
    private static Map<String, Rect> sent;

    private CloseToIcon() {
    }

    /** Called at the start of {@code HomeActivity.onNewIntent}, before Niagara removes the extra. */
    public static void onHomeIntent(Activity activity, Intent intent) {
        try {
            if (intent == null || !intent.hasCategory(Intent.CATEGORY_HOME)) {
                return;
            }
            returned = true;
            Bundle closing = intent.getBundleExtra("gesture_nav_contract_v1");
            Message callback = closing == null ? null
                    : (Message) closing.getParcelable("android.intent.extra.REMOTE_CALLBACK");
            if (callback != null && callback.replyTo != null) {
                oneUi = callback.replyTo.getBinder();
            }
        } catch (Throwable error) {
            Log.w(TAG, "Cannot read the Home intent", error);
        }
    }

    /** Called at the start of {@code HomeActivity.onWindowFocusChanged}. */
    public static void onHomeFocusChanged(Activity activity, boolean hasFocus) {
        HANDLER.removeCallbacks(REFRESH);
        if (hasFocus && returned && "samsung".equalsIgnoreCase(Build.MANUFACTURER)) {
            home = new WeakReference<>(activity);
            HANDLER.postDelayed(REFRESH, SETTLE_MS);
        }
    }

    private static final Runnable REFRESH = new Runnable() {
        @Override
        public void run() {
            try {
                Activity activity = home.get();
                if (activity == null || sending || failures >= MAX_FAILURES || !hasShizuku(activity)) {
                    return;
                }
                returned = false;
                loadApps(activity.getApplicationContext());
            } catch (Throwable error) {
                Log.w(TAG, "Cannot use Shizuku", error);
            }
        }
    };

    /** Asks for the permission once; later it can be changed in the Shizuku app. */
    private static boolean hasShizuku(Context context) {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) {
            return false;
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            return true;
        }
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        if (!preferences.getBoolean(ASKED, false)) {
            preferences.edit().putBoolean(ASKED, true).apply();
            Shizuku.requestPermission(0);
        }
        return false;
    }

    /** Listing the apps takes a moment, so it happens on another thread. */
    private static void loadApps(final Context context) {
        new Thread(() -> {
            try {
                PackageManager packages = context.getPackageManager();
                List<ResolveInfo> apps = packages.queryIntentActivities(
                        new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
                String oneUiApk = packages.getApplicationInfo(ONE_UI_HOME, 0).sourceDir;
                HANDLER.post(() -> findIcons(apps, oneUiApk));
            } catch (Throwable error) {
                Log.w(TAG, "Cannot list the apps", error);
            }
        }, TAG).start();
    }

    private static void findIcons(List<ResolveInfo> apps, String oneUiApk) {
        Activity activity = home.get();
        if (activity == null || sending) {
            return;
        }
        if (!activity.hasWindowFocus()
                || activity.getResources().getConfiguration().orientation != Configuration.ORIENTATION_PORTRAIT) {
            returned = true;
            return;
        }
        try {
            IconFinder finder = new IconFinder(activity);
            Map<String, Rect> icons = new LinkedHashMap<>();
            for (ResolveInfo app : apps) {
                String name = app.activityInfo.packageName;
                if (!icons.containsKey(name)) {
                    Rect position = finder.find(new ComponentName(name, app.activityInfo.name));
                    if (position != null) {
                        icons.put(name, position);
                    }
                }
            }
            // The user already opened the alphabet or the search page. The last positions still apply, because
            // Niagara goes back to the top of its list later; the next return home checks them again.
            if (icons.isEmpty() || finder.isScrolled()) {
                Log.i(TAG, "Kept the last positions: " + (icons.isEmpty() ? "no icons" : "list is scrolled"));
                return;
            }
            if (!icons.equals(sent) || oneUi != sentTo) {
                send(activity, icons, oneUiApk);
            }
        } catch (Throwable error) {
            Log.w(TAG, "Cannot find the icons", error);
        }
    }

    private static void send(Context context, Map<String, Rect> icons, String oneUiApk) {
        IBinder target = oneUi;
        Shizuku.UserServiceArgs service = new Shizuku.UserServiceArgs(
                new ComponentName(context.getPackageName(), ChipListService.class.getName()))
                .daemon(false).processNameSuffix("close_to_icon").version(1);
        ServiceConnection connection = new ServiceConnection() {
            private boolean started;

            @Override
            public void onServiceConnected(ComponentName name, IBinder binder) {
                if (started || !sending) {
                    return;
                }
                started = true;
                // The service waits for One UI, so keep that off the main thread.
                new Thread(() -> {
                    boolean done = transact(binder, icons, oneUiApk);
                    HANDLER.post(() -> {
                        if (done) {
                            sent = icons;
                            sentTo = target;
                            failures = 0;
                        } else {
                            failures++;
                        }
                        HANDLER.removeCallbacksAndMessages(this);
                        stop(service, this);
                    });
                }, TAG).start();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
            }
        };
        sending = true;
        HANDLER.postAtTime(() -> stop(service, connection), connection,
                android.os.SystemClock.uptimeMillis() + SERVICE_TIMEOUT_MS);
        try {
            Shizuku.bindUserService(service, connection);
        } catch (Throwable error) {
            Log.w(TAG, "Cannot start the service", error);
            HANDLER.removeCallbacksAndMessages(connection);
            sending = false;
        }
    }

    private static void stop(Shizuku.UserServiceArgs service, ServiceConnection connection) {
        sending = false;
        try {
            Shizuku.unbindUserService(service, connection, true);
        } catch (Throwable error) {
            Log.w(TAG, "Cannot stop the service", error);
        }
    }

    /** Runs on its own thread. */
    private static boolean transact(IBinder binder, Map<String, Rect> icons, String oneUiApk) {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(ChipListService.DESCRIPTOR);
            data.writeString(oneUiApk);
            data.writeInt(icons.size());
            for (Map.Entry<String, Rect> icon : icons.entrySet()) {
                data.writeString(icon.getKey());
                icon.getValue().writeToParcel(data, 0);
            }
            binder.transact(ChipListService.SEND, data, reply, 0);
            reply.readException();
            Log.i(TAG, "Sent " + icons.size() + " icon positions");
            return true;
        } catch (Throwable error) {
            Log.w(TAG, "One UI did not take the icon positions", error);
            return false;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}

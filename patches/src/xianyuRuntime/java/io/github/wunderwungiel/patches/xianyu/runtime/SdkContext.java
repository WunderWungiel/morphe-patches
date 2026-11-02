package io.github.wunderwungiel.patches.xianyu.runtime;

import android.app.Application;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.cert.CertificateFactory;
import java.util.Arrays;
import java.util.zip.ZipFile;

/** Context used only by the analyzed SecurityGuard initializer. */
public final class SdkContext extends Application {
    private static SdkContext instance;
    private final Application real;
    private final ApplicationInfo sdkInfo;
    private final PackageManager manager;

    private SdkContext(Application real) throws Exception {
        this.real = real;
        attachBaseContext(real);
        byte[] archive;
        try (InputStream input = real.getAssets().open("morphe/xianyu/sdk-identity.zip")) {
            archive = read(input);
        }
        File identity = new File(real.getFilesDir(), "morphe-xianyu-sdk-identity-v1.apk");
        boolean matches = false;
        if (identity.isFile()) {
            try (InputStream input = new FileInputStream(identity)) {
                matches = Arrays.equals(archive, read(input));
            }
        }
        if (!matches) {
            File temporary = File.createTempFile("xianyu-sdk-", ".tmp", real.getFilesDir());
            try {
                try (FileOutputStream output = new FileOutputStream(temporary)) {
                    output.write(archive);
                    output.getFD().sync();
                }
                if (!temporary.setReadOnly() || !temporary.renameTo(identity)) {
                    throw new java.io.IOException("Cannot prepare SecurityGuard identity archive");
                }
            } finally {
                temporary.delete();
            }
        }
        Signature original;
        try (ZipFile zip = new ZipFile(identity);
             InputStream input = zip.getInputStream(zip.getEntry("META-INF/BNDLTOOL.RSA"))) {
            byte[] certificate = CertificateFactory.getInstance("X.509").generateCertificates(input)
                .iterator().next().getEncoded();
            if (!hex(MessageDigest.getInstance("SHA-256").digest(certificate)).equals(
                    "e4c15e30502f8da0e878e0fe73877403b8d99f8f761809507a6512ecfed84909")) {
                throw new SecurityException("Unexpected Xianyu public certificate");
            }
            original = new Signature(certificate);
        }
        sdkInfo = new ApplicationInfo(real.getApplicationInfo());
        sdkInfo.sourceDir = identity.getAbsolutePath();
        sdkInfo.publicSourceDir = identity.getAbsolutePath();
        manager = new SdkPackageManager(real.getPackageManager(), original, identity.getAbsolutePath());
    }

    public static synchronized Context wrap(Context context) {
        if (context == null || context instanceof SdkContext) return context;
        Context app = context.getApplicationContext();
        if (!(app instanceof Application)) return context;
        try {
            if (instance == null) instance = new SdkContext((Application) app);
            return instance;
        } catch (Exception error) {
            Log.e("XianyuSdkContext", "Cannot prepare scoped SecurityGuard context", error);
            return context;
        }
    }

    private static byte[] read(InputStream input) throws java.io.IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int size;
        while ((size = input.read(buffer)) != -1) {
            if (output.size() + size > 1024 * 1024) throw new java.io.IOException("Identity archive is too large");
            output.write(buffer, 0, size);
        }
        return output.toByteArray();
    }

    private static String hex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte value : bytes) result.append(String.format(java.util.Locale.ROOT, "%02x", value & 255));
        return result.toString();
    }

    @Override public Context getApplicationContext() { return this; }
    @Override public ApplicationInfo getApplicationInfo() { return sdkInfo; }
    @Override public PackageManager getPackageManager() { return manager; }
    @Override public String getPackageCodePath() { return sdkInfo.sourceDir; }
    @Override public String getPackageResourcePath() { return sdkInfo.publicSourceDir; }
    @Override public void registerActivityLifecycleCallbacks(ActivityLifecycleCallbacks callback) {
        real.registerActivityLifecycleCallbacks(callback);
    }
    @Override public void unregisterActivityLifecycleCallbacks(ActivityLifecycleCallbacks callback) {
        real.unregisterActivityLifecycleCallbacks(callback);
    }
    @Override public void registerComponentCallbacks(android.content.ComponentCallbacks callback) {
        real.registerComponentCallbacks(callback);
    }
    @Override public void unregisterComponentCallbacks(android.content.ComponentCallbacks callback) {
        real.unregisterComponentCallbacks(callback);
    }
}

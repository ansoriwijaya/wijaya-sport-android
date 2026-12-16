package com.wijaya.gamespace;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * Shizuku UserService. This first engine milestone is deliberately read-only:
 * it verifies the shell identity and discovers which GameManager shell commands
 * the current Android build actually exposes. It does not change system settings.
 */
public final class ShizukuShellService extends Binder {
    public static final String DESCRIPTOR = "com.wijaya.gamespace.IShizukuShell";
    public static final int TRANSACTION_DIAGNOSTICS = IBinder.FIRST_CALL_TRANSACTION;

    public ShizukuShellService() {
        attachInterface(null, DESCRIPTOR);
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == TRANSACTION_DIAGNOSTICS) {
            data.enforceInterface(DESCRIPTOR);
            reply.writeNoException();
            reply.writeString(runDiagnostics());
            return true;
        }
        return super.onTransact(code, data, reply, flags);
    }

    private String runDiagnostics() {
        StringBuilder out = new StringBuilder();
        String[] commands = {
            "/system/bin/id",
            "cmd game help",
            "cmd game list"
        };
        for (String command : commands) {
            out.append("$ ").append(command).append('\n');
            Process process = null;
            try {
                process = new ProcessBuilder("/system/bin/sh", "-c", command)
                        .redirectErrorStream(true).start();
                boolean finished = process.waitFor(6, TimeUnit.SECONDS);
                if (!finished) {
                    process.destroyForcibly();
                    out.append("[timeout]\n");
                    continue;
                }
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    int count = 0;
                    while ((line = reader.readLine()) != null && count++ < 45) {
                        out.append(line).append('\n');
                    }
                }
                out.append("[exit ").append(process.exitValue()).append("]\n");
            } catch (Exception e) {
                if (process != null) process.destroyForcibly();
                out.append("[error: ").append(e.getClass().getSimpleName()).append("]\n");
            }
            out.append('\n');
        }
        String result = out.toString();
        return result.length() > 6500 ? result.substring(0, 6500) : result;
    }
}

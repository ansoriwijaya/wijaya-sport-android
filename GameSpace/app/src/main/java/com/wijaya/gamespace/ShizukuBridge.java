package com.wijaya.gamespace;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import rikka.shizuku.Shizuku;

/** Small client for the Shizuku UserService read-only diagnostics. */
public final class ShizukuBridge {
    public interface Callback {
        void onConnected();
        void onDisconnected();
        void onResult(String result);
    }

    private final Context context;
    private final Callback callback;
    private Shizuku.UserServiceArgs args;
    private IBinder remote;
    private boolean binding;

    public ShizukuBridge(Context context, Callback callback) {
        this.context = context.getApplicationContext();
        this.callback = callback;
    }

    public void connect() {
        if (!Shizuku.pingBinder()) {
            callback.onResult("Shizuku tidak aktif. Jalankan layanan Shizuku terlebih dahulu.");
            return;
        }
        if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            callback.onResult("Izin Shizuku untuk Wijaya Game Space X belum diberikan.");
            return;
        }
        if (remote != null && remote.isBinderAlive()) {
            inspect();
            return;
        }
        if (binding) return;
        binding = true;
        args = new Shizuku.UserServiceArgs(
                new ComponentName(context, ShizukuShellService.class))
                .tag("wijaya-game-space-x-shell-diagnostics")
                .daemon(false)
                .version(1);
        try {
            Shizuku.bindUserService(args, new ServiceConnection() {
                @Override public void onServiceConnected(ComponentName name, IBinder service) {
                    binding = false;
                    remote = service;
                    callback.onConnected();
                    inspect();
                }
                @Override public void onServiceDisconnected(ComponentName name) {
                    binding = false;
                    remote = null;
                    callback.onDisconnected();
                }
            });
        } catch (RuntimeException e) {
            binding = false;
            callback.onResult("Gagal menghubungkan UserService: " + e.getClass().getSimpleName());
        }
    }

    public void inspect() {
        if (remote == null || !remote.isBinderAlive()) {
            callback.onResult("Jembatan Shizuku belum tersambung.");
            return;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(ShizukuShellService.DESCRIPTOR);
            remote.transact(ShizukuShellService.TRANSACTION_DIAGNOSTICS, data, reply, 0);
            reply.readException();
            callback.onResult(reply.readString());
        } catch (RemoteException | RuntimeException e) {
            callback.onResult("Pemeriksaan gagal: " + e.getClass().getSimpleName());
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    public void close() {
        if (args != null) {
            try {
                Shizuku.unbindUserService(args, null, false);
            } catch (RuntimeException ignored) { }
        }
        remote = null;
        binding = false;
    }
}

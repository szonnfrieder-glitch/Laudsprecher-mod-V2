Add-Type -TypeDefinition @'
using System;
using System.Diagnostics;
using System.Runtime.InteropServices;

[ComImport, Guid("BCDE0395-E52F-467C-8E3D-C4579291692E")] class DeviceEnumeratorClass {}
[Guid("A95664D2-9614-4F35-A746-DE8DB63617E6"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IDeviceEnumerator { int Enum(); int GetDefault(int flow, int role, out IDevice device); }
[Guid("D666063F-1587-4E43-81F1-B948E807363F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IDevice { int Activate(ref Guid iid, int ctx, IntPtr p, [MarshalAs(UnmanagedType.IUnknown)] out object o); }
[Guid("77AA99A0-1BD6-484F-8BC7-2C654C9A9B6F"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISessionManager { int A(); int B(); int GetEnumerator(out ISessionEnumerator e); }
[Guid("E2F5BB11-0570-40CA-ACDD-3AA01277DEE8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISessionEnumerator { int GetCount(out int n); int GetSession(int i, [MarshalAs(UnmanagedType.IUnknown)] out object s); }
[Guid("bfb7ff88-7239-4fc9-8fa2-07c950be9c6d"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface ISession2 { int A(); int B(); int C(); int D(); int E(); int F(); int G(); int H(); int I(); int J(); int K(); int GetProcessId(out uint pid); }
[Guid("87CE5498-68D6-44E5-9215-6DA47EF883D8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
interface IVolume { int SetMasterVolume(float level, ref Guid context); }

public static class Speaker {
    [DllImport("user32.dll")] static extern void keybd_event(byte key, byte scan, uint flags, UIntPtr extra);
    [DllImport("user32.dll")] static extern IntPtr SendMessage(IntPtr window, uint msg, IntPtr w, IntPtr l);

    public static void Key(byte key) { keybd_event(key, 0, 0, UIntPtr.Zero); keybd_event(key, 0, 2, UIntPtr.Zero); }

    public static void Pause() {
        foreach (Process p in Process.GetProcessesByName("Spotify"))
            if (p.MainWindowHandle != IntPtr.Zero)
                SendMessage(p.MainWindowHandle, 0x319, IntPtr.Zero, (IntPtr)(47 << 16));
    }

    public static void Volume(float level) {
        IDevice device;
        ((IDeviceEnumerator)new DeviceEnumeratorClass()).GetDefault(0, 1, out device);
        Guid iid = typeof(ISessionManager).GUID;
        object o;
        device.Activate(ref iid, 23, IntPtr.Zero, out o);
        ISessionEnumerator sessions;
        ((ISessionManager)o).GetEnumerator(out sessions);
        int count;
        sessions.GetCount(out count);
        for (int i = 0; i < count; i++) {
            object s;
            sessions.GetSession(i, out s);
            uint pid;
            ((ISession2)s).GetProcessId(out pid);
            try {
                if (Process.GetProcessById((int)pid).ProcessName != "Spotify") continue;
            } catch (ArgumentException) { continue; }
            Guid context = Guid.Empty;
            ((IVolume)s).SetMasterVolume(level, ref context);
        }
    }
}
'@

while ($null -ne ($line = [Console]::In.ReadLine())) {
    $parts = $line.Split(' ')
    switch ($parts[0]) {
        'toggle' { [Speaker]::Key(0xB3) }
        'next'   { [Speaker]::Key(0xB0) }
        'prev'   { [Speaker]::Key(0xB1) }
        'pause'  { [Speaker]::Pause() }
        'volume' { [Speaker]::Volume([int]$parts[1] / 100) }
    }
}
# Minecraft wurde beendet: Lautstaerke zuruecksetzen
[Speaker]::Volume(1)

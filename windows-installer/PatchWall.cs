using System;
using System.Linq;
using System.Text.RegularExpressions;

namespace TvHomeInstaller
{
    internal sealed class PatchWallChoice
    {
        internal bool Enabled;
        internal bool FirstInstall;
    }

    internal sealed partial class Tv
    {
        private const string PatchApp = "com.mitv.tvhome.atv";
        private const string PatchUpdater = "com.xiaomi.mitv.updateservice";
        private const string PatchBackup = "tvhome_patchwall_restore_v1";
        private const string PatchEnabled = "patchwall_enable";
        private const string PatchDefault = "set_patchwall_default";

        private sealed class PatchState
        {
            internal string App, Updater, Visible, Preferred;

            internal string Encode()
            {
                return string.Join("_", App, Updater, Visible, Preferred);
            }

            internal static PatchState Decode(string record)
            {
                // Only known states can reach a shell command, even when a TV supplies the record.
                if (!Regex.IsMatch(record, @"\A[013][01]_[013][01]_(true|false|null)_(0|1|null)\z"))
                    throw new InvalidOperationException("Состояние PatchWall на этом ТВ не поддерживается.");
                var fields = record.Split('_');
                return new PatchState { App = fields[0], Updater = fields[1], Visible = fields[2], Preferred = fields[3] };
            }
        }

        private string PatchMode(string package)
        {
            string dump = Shell("dumpsys", "package", package);
            var profile = Regex.Match(dump, @"(?m)^\s*User 0: [^\r\n]*\binstalled=true\b[^\r\n]*\bhidden=false\b[^\r\n]*\bsuspended=(true|false)\b[^\r\n]*\benabled=([013])\b");
            // Permissions granted to a shared system UID also appear on its unrelated apps.
            var requests = Regex.Match(dump, @"(?ms)^[ \t]*requested permissions:[ \t]*\r?\n(.*?)(?=^[ \t]*(?:install permissions:|runtime permissions:|User \d+:)|\z)");
            if (!profile.Success || !requests.Success ||
                requests.Groups[1].Value.Contains("android.permission.TV_INPUT_HARDWARE") ||
                dump.Contains("android.media.tv.TvInputService"))
                throw new InvalidOperationException("Пакет Xiaomi занят системной функцией или недоступен.");
            return profile.Groups[2].Value + (profile.Groups[1].Value == "true" ? "1" : "0");
        }

        private PatchState ReadPatchState()
        {
            return PatchState.Decode(string.Join("_", PatchMode(PatchApp), PatchMode(PatchUpdater),
                Shell("settings", "get", "global", PatchEnabled),
                Shell("settings", "get", "global", PatchDefault)));
        }

        private bool SupportsPatchWall()
        {
            if (user != "0" || !Shell("getprop", "ro.product.manufacturer").Equals("Xiaomi", StringComparison.OrdinalIgnoreCase))
                return false;
            string[] installed = Lines(Shell("pm", "list", "packages", "-s", "--user", user));
            if (!installed.Contains("package:" + PatchApp) || !installed.Contains("package:" + PatchUpdater))
                return false;
            // Some firmwares use PatchWall itself as the stock HOME. Keep those under the existing Home guard.
            if (StockPackages.Contains(PatchApp) || StockPackages.Contains(PatchUpdater)) return false;
            foreach (string handler in new[] { ResolvedPackage(), ResolvedPackage(Shell("cmd", "package",
                "resolve-activity", "--brief", "--user", user, "-a", "android.settings.SETTINGS")),
                ResolvedPackage(Shell("cmd", "package", "resolve-activity", "--brief", "--user", user,
                    "-a", "android.intent.action.VIEW", "-t", "vnd.android.cursor.item/channel")) })
                if (handler == PatchApp || handler == PatchUpdater) return false;
            return true;
        }

        internal PatchWallChoice ReadPatchWall()
        {
            try
            {
                if (!SupportsPatchWall()) return null;
                var state = ReadPatchState();
                bool enabled = state.App == "00" || state.App == "10";
                return new PatchWallChoice {
                    Enabled = enabled,
                    FirstInstall = enabled && !Lines(Shell("pm", "list", "packages", "--user", user, NewPackage))
                        .Contains("package:" + NewPackage)
                };
            }
            catch (InvalidOperationException) { return null; }
        }

        private void ApplyPatchMode(string package, string desired)
        {
            string current = PatchMode(package);
            if (current == desired) return;
            RequireActiveProfile();
            if (current[0] != desired[0])
            {
                string command = desired[0] == '3' ? "disable-user" : desired[0] == '1' ? "enable" : "default-state";
                Shell("pm", command, "--user", user, package);
            }
            if (current[1] != desired[1])
                Shell("pm", desired[1] == '1' ? "suspend" : "unsuspend", "--user", user, package);
            if (PatchMode(package) != desired) throw new InvalidOperationException("ТВ не применил состояние " + package + ".");
        }

        private void ApplyPatchState(PatchState target)
        {
            // Block the installer first. When restoring, let the installer run only after the UI is back.
            if (target.Updater == "31") ApplyPatchMode(PatchUpdater, target.Updater);
            ApplyPatchMode(PatchApp, target.App);
            RequireActiveProfile();
            if (target.Visible != "null" && Shell("settings", "get", "global", PatchEnabled) != target.Visible)
                Shell("settings", "put", "global", PatchEnabled, target.Visible);
            if (target.Preferred != "null" && Shell("settings", "get", "global", PatchDefault) != target.Preferred)
                Shell("settings", "put", "global", PatchDefault, target.Preferred);
            if (target.Updater != "31") ApplyPatchMode(PatchUpdater, target.Updater);
            if (ReadPatchState().Encode() != target.Encode())
                throw new InvalidOperationException("Телевизор не подтвердил переключение PatchWall.");
        }

        private string PatchRecord()
        {
            return Shell("settings", "--user", user, "get", "secure", PatchBackup);
        }

        private void WritePatchRecord(string value)
        {
            RequireActiveProfile();
            if (value == "null") Shell("settings", "--user", user, "delete", "secure", PatchBackup);
            else Shell("settings", "--user", user, "put", "secure", PatchBackup, PatchState.Decode(value).Encode());
            if (PatchRecord() != value) throw new InvalidOperationException("Не удалось сохранить состояние PatchWall на ТВ.");
        }

        internal void SwitchPatchWall(bool enable, Action<string> progress)
        {
            RequireActiveProfile();
            if (!SupportsPatchWall()) throw new InvalidOperationException("Отдельное управление PatchWall на этом ТВ недоступно.");
            var before = ReadPatchState();
            string previousHome = ResolvedPackage();
            if (!enable)
            {
                VerifyNewHome();
                if (ResolvedPackage() != NewPackage)
                    throw new InvalidOperationException("Сначала назначьте TV Home Launcher основным экраном.");
            }
            string record = PatchRecord();
            var saved = record == "null" ? null : PatchState.Decode(record);
            // Older versions used disable-user before the installer had a restore record.
            var target = enable ? saved ?? new PatchState { App = "00", Updater = "00",
                Visible = before.Visible == "null" ? "null" : "true", Preferred = before.Preferred == "null" ? "null" : "1" }
                : new PatchState { App = "31", Updater = "31",
                Visible = before.Visible == "null" ? "null" : "false", Preferred = before.Preferred == "null" ? "null" : "0" };
            if (before.Encode() == target.Encode()) return;
            progress(enable ? "Восстанавливаю PatchWall…" : "Отключаю PatchWall и его службу обновления…");
            try
            {
                if (!enable && saved == null) WritePatchRecord(before.Encode());
                ApplyPatchState(target);
                if (ResolvedPackage() != previousHome) throw new InvalidOperationException("Изменился получатель Home.");
                if (enable && saved != null) WritePatchRecord("null");
            }
            catch (Exception failure)
            {
                try
                {
                    ApplyPatchState(before);
                    if (PatchRecord() != record) WritePatchRecord(record);
                    if (previousHome != null && ResolvedPackage() != previousHome) SetHome(previousHome);
                }
                catch (Exception recovery)
                {
                    throw new InvalidOperationException("Подключитесь снова и проверьте PatchWall. " +
                        failure.Message + " Восстановление: " + recovery.Message, failure);
                }
                throw new InvalidOperationException("Возвращено прежнее состояние PatchWall. " + failure.Message, failure);
            }
            progress(enable ? "PatchWall восстановлен." : "PatchWall и его обновления через Xiaomi выключены.");
        }
    }
}

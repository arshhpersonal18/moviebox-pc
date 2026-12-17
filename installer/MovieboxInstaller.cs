using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Threading.Tasks;
using System.Windows.Forms;
using Microsoft.Win32;

namespace MovieboxInstaller
{
    static class Program
    {
        [STAThread]
        static void Main(string[] args)
        {
            if (args.Length > 0 && args[0].Equals("--silent", StringComparison.OrdinalIgnoreCase))
            {
                string dir = args.Length > 1 ? args[1] : DefaultInstallDir();
                InstallerCore.Install(dir, true, true, null);
                return;
            }

            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new InstallerForm());
        }

        public static string DefaultInstallDir()
        {
            return Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "Programs",
                "Moviebox"
            );
        }
    }

    static class InstallerCore
    {
        public static void Install(string targetDir, bool desktopShortcut, bool startMenuShortcut, Action<int, string> onProgress)
        {
            if (onProgress != null) onProgress(4, "Checking running instances...");
            try
            {
                foreach (Process p in Process.GetProcessesByName("Moviebox"))
                {
                    try { p.Kill(); p.WaitForExit(2000); } catch { }
                }
            }
            catch { }

            if (onProgress != null) onProgress(8, "Preparing installation directory...");
            Directory.CreateDirectory(targetDir);

            string tempZip = Path.Combine(Path.GetTempPath(), "MovieboxPayload_" + Guid.NewGuid().ToString("N") + ".zip");
            try
            {
                using (Stream res = Assembly.GetExecutingAssembly().GetManifestResourceStream("MovieboxPayload.zip"))
                {
                    if (res == null) throw new InvalidOperationException("Embedded payload not found.");
                    using (FileStream fs = File.Create(tempZip))
                    {
                        res.CopyTo(fs);
                    }
                }

                if (onProgress != null) onProgress(20, "Extracting Moviebox files...");
                using (ZipArchive archive = ZipFile.OpenRead(tempZip))
                {
                    int total = Math.Max(1, archive.Entries.Count);
                    int done = 0;
                    foreach (ZipArchiveEntry entry in archive.Entries)
                    {
                        string destPath = Path.GetFullPath(Path.Combine(targetDir, entry.FullName));
                        if (!destPath.StartsWith(Path.GetFullPath(targetDir), StringComparison.OrdinalIgnoreCase))
                            continue;

                        if (string.IsNullOrEmpty(entry.Name))
                        {
                            Directory.CreateDirectory(destPath);
                        }
                        else
                        {
                            Directory.CreateDirectory(Path.GetDirectoryName(destPath));
                            entry.ExtractToFile(destPath, true);
                        }
                        done++;
                        if (done % 10 == 0 || done == total)
                        {
                            int pct = 20 + (int)(65.0 * done / total);
                            if (onProgress != null) onProgress(pct, "Installing (" + done + "/" + total + " files)...");
                        }
                    }
                }
            }
            finally
            {
                if (File.Exists(tempZip))
                {
                    try { File.Delete(tempZip); } catch { }
                }
            }

            string exePath = Path.Combine(targetDir, "Moviebox.exe");
            if (onProgress != null) onProgress(88, "Creating shortcuts...");

            if (desktopShortcut)
            {
                string desktopLnk = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), "Moviebox.lnk");
                CreateShortcut(desktopLnk, exePath, targetDir);
            }

            if (startMenuShortcut)
            {
                string startDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), "Moviebox");
                Directory.CreateDirectory(startDir);
                CreateShortcut(Path.Combine(startDir, "Moviebox.lnk"), exePath, targetDir);
            }

            if (onProgress != null) onProgress(95, "Registering application...");
            RegisterUninstaller(targetDir, exePath);
            if (onProgress != null) onProgress(100, "Installation complete.");
        }

        private static void CreateShortcut(string lnkPath, string targetExe, string workDir)
        {
            try
            {
                Type shellType = Type.GetTypeFromProgID("WScript.Shell");
                if (shellType == null) return;
                dynamic shell = Activator.CreateInstance(shellType);
                dynamic shortcut = shell.CreateShortcut(lnkPath);
                shortcut.TargetPath = targetExe;
                shortcut.WorkingDirectory = workDir;
                shortcut.IconLocation = targetExe + ",0";
                shortcut.Description = "Moviebox Desktop";
                shortcut.Save();
            }
            catch { }
        }

        private static void RegisterUninstaller(string targetDir, string exePath)
        {
            try
            {
                string uninstallBat = Path.Combine(targetDir, "Uninstall.bat");
                File.WriteAllText(uninstallBat,
                    "@echo off\r\n" +
                    "taskkill /F /IM Moviebox.exe >nul 2>&1\r\n" +
                    "del /F /Q \"%USERPROFILE%\\Desktop\\Moviebox.lnk\" >nul 2>&1\r\n" +
                    "rmdir /S /Q \"%APPDATA%\\Microsoft\\Windows\\Start Menu\\Programs\\Moviebox\" >nul 2>&1\r\n" +
                    "reg delete \"HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\Moviebox\" /f >nul 2>&1\r\n" +
                    "start /b \"\" cmd /c \"timeout /t 1 >nul & rmdir /S /Q \\\"" + targetDir + "\\\"\"\r\n"
                );

                using (RegistryKey key = Registry.CurrentUser.CreateSubKey(@"Software\Microsoft\Windows\CurrentVersion\Uninstall\Moviebox"))
                {
                    key.SetValue("DisplayName", "Moviebox Desktop");
                    key.SetValue("DisplayVersion", "1.0.0");
                    key.SetValue("Publisher", "Arshit Gautam");
                    key.SetValue("InstallLocation", targetDir);
                    key.SetValue("DisplayIcon", exePath + ",0");
                    key.SetValue("UninstallString", "\"" + uninstallBat + "\"");
                    key.SetValue("NoModify", 1, RegistryValueKind.DWord);
                    key.SetValue("NoRepair", 1, RegistryValueKind.DWord);
                }
            }
            catch { }
        }
    }

    class CyanProgressBar : Control
    {
        private int val;
        public int Value
        {
            get { return val; }
            set { val = Math.Min(100, Math.Max(0, value)); Invalidate(); }
        }

        public CyanProgressBar()
        {
            DoubleBuffered = true;
            Height = 8;
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
            using (var track = new SolidBrush(Color.FromArgb(23, 26, 32)))
                e.Graphics.FillRectangle(track, 0, 0, Width, Height);

            int fillW = (int)(Width * (val / 100.0));
            if (fillW > 0)
            {
                using (var fill = new SolidBrush(Color.FromArgb(0, 210, 255)))
                    e.Graphics.FillRectangle(fill, 0, 0, fillW, Height);
            }
        }
    }

    class InstallerForm : Form
    {
        private readonly TextBox pathBox;
        private readonly CheckBox chkDesktop;
        private readonly CheckBox chkStartMenu;
        private readonly CheckBox chkLaunch;
        private readonly CyanProgressBar progress;
        private readonly Label statusLabel;
        private readonly Button installBtn;
        private readonly Button browseBtn;
        private readonly Button closeBtn;
        private Point dragStart;
        private bool finished = false;

        public InstallerForm()
        {
            Text = "Moviebox Setup";
            Size = new Size(540, 390);
            FormBorderStyle = FormBorderStyle.None;
            StartPosition = FormStartPosition.CenterScreen;
            BackColor = Color.FromArgb(7, 8, 10);
            ForeColor = Color.FromArgb(232, 233, 237);
            Font = new Font("Segoe UI", 9.5f);
            DoubleBuffered = true;

            try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { }

            MouseDown += (s, e) => { if (e.Button == MouseButtons.Left) dragStart = e.Location; };
            MouseMove += (s, e) =>
            {
                if (e.Button == MouseButtons.Left)
                    Location = new Point(Left + e.X - dragStart.X, Top + e.Y - dragStart.Y);
            };

            closeBtn = new Button
            {
                Text = "✕",
                Location = new Point(496, 10),
                Size = new Size(32, 32),
                FlatStyle = FlatStyle.Flat,
                ForeColor = Color.FromArgb(150, 155, 165),
                BackColor = Color.Transparent,
                Font = new Font("Segoe UI", 10f)
            };
            closeBtn.FlatAppearance.BorderSize = 0;
            closeBtn.FlatAppearance.MouseOverBackColor = Color.FromArgb(30, 34, 42);
            closeBtn.Click += (s, e) => Close();

            var title = new Label
            {
                Text = "Moviebox Desktop",
                Font = new Font("Segoe UI", 18f, FontStyle.Bold),
                ForeColor = Color.FromArgb(232, 233, 237),
                Location = new Point(84, 24),
                AutoSize = true
            };

            var sub = new Label
            {
                Text = "v1.0.0  ·  ~135 MB required  ·  Zero sign-in, bundled Java runtime",
                ForeColor = Color.FromArgb(0, 210, 255),
                Location = new Point(86, 58),
                AutoSize = true
            };

            var pathLabel = new Label
            {
                Text = "Install Location",
                ForeColor = Color.FromArgb(150, 155, 165),
                Location = new Point(30, 106),
                AutoSize = true
            };

            pathBox = new TextBox
            {
                Text = Program.DefaultInstallDir(),
                Location = new Point(30, 128),
                Size = new Size(382, 28),
                BackColor = Color.FromArgb(16, 18, 22),
                ForeColor = Color.FromArgb(232, 233, 237),
                BorderStyle = BorderStyle.FixedSingle
            };

            browseBtn = new Button
            {
                Text = "Browse",
                Location = new Point(420, 127),
                Size = new Size(88, 27),
                FlatStyle = FlatStyle.Flat,
                BackColor = Color.FromArgb(23, 26, 32),
                ForeColor = Color.FromArgb(232, 233, 237)
            };
            browseBtn.FlatAppearance.BorderColor = Color.FromArgb(46, 52, 64);
            browseBtn.Click += (s, e) =>
            {
                using (var dlg = new FolderBrowserDialog())
                {
                    dlg.SelectedPath = pathBox.Text;
                    if (dlg.ShowDialog() == DialogResult.OK)
                        pathBox.Text = Path.Combine(dlg.SelectedPath, "Moviebox");
                }
            };

            chkDesktop = new CheckBox { Text = "Create Desktop shortcut", Checked = true, Location = new Point(30, 170), AutoSize = true };
            chkStartMenu = new CheckBox { Text = "Create Start Menu shortcut", Checked = true, Location = new Point(30, 196), AutoSize = true };
            chkLaunch = new CheckBox { Text = "Launch Moviebox after install", Checked = true, Location = new Point(30, 222), AutoSize = true };

            progress = new CyanProgressBar
            {
                Location = new Point(30, 270),
                Size = new Size(478, 8)
            };

            statusLabel = new Label
            {
                Text = "Ready to install.",
                ForeColor = Color.FromArgb(150, 155, 165),
                Location = new Point(30, 290),
                Size = new Size(340, 22)
            };

            installBtn = new Button
            {
                Text = "Install Now",
                Location = new Point(392, 324),
                Size = new Size(116, 36),
                FlatStyle = FlatStyle.Flat,
                BackColor = Color.FromArgb(0, 210, 255),
                ForeColor = Color.FromArgb(4, 16, 24),
                Font = new Font("Segoe UI", 9.5f, FontStyle.Bold)
            };
            installBtn.FlatAppearance.BorderSize = 0;
            installBtn.Click += async (s, e) => await StartInstall();

            Controls.AddRange(new Control[] { closeBtn, title, sub, pathLabel, pathBox, browseBtn, chkDesktop, chkStartMenu, chkLaunch, progress, statusLabel, installBtn });
        }

        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e);
            Graphics g = e.Graphics;
            g.SmoothingMode = SmoothingMode.AntiAlias;

            using (var border = new Pen(Color.FromArgb(40, 45, 56), 1))
                g.DrawRectangle(border, 0, 0, Width - 1, Height - 1);

            // Draw Moviebox vector logo at (28, 24) 44x44
            float ox = 28f, oy = 24f, sc = 44f / 48f;
            PointF[] hex = new[] {
                new PointF(ox + 24*sc, oy + 4*sc),
                new PointF(ox + 42*sc, oy + 13.5f*sc),
                new PointF(ox + 42*sc, oy + 34.5f*sc),
                new PointF(ox + 24*sc, oy + 44*sc),
                new PointF(ox + 6*sc, oy + 34.5f*sc),
                new PointF(ox + 6*sc, oy + 13.5f*sc)
            };
            using (var cyanPen = new Pen(Color.FromArgb(0, 210, 255), 2.4f) { LineJoin = LineJoin.Round })
                g.DrawPolygon(cyanPen, hex);

            PointF[] mPts = new[] {
                new PointF(ox + 14*sc, oy + 31*sc),
                new PointF(ox + 14*sc, oy + 17*sc),
                new PointF(ox + 24*sc, oy + 26*sc),
                new PointF(ox + 34*sc, oy + 17*sc),
                new PointF(ox + 34*sc, oy + 31*sc)
            };
            using (var mPen = new Pen(Color.FromArgb(232, 233, 237), 2.6f) { StartCap = LineCap.Round, EndCap = LineCap.Round, LineJoin = LineJoin.Round })
                g.DrawLines(mPen, mPts);

            PointF[] dia = new[] {
                new PointF(ox + 24*sc, oy + 11.5f*sc),
                new PointF(ox + 27*sc, oy + 15*sc),
                new PointF(ox + 24*sc, oy + 18.5f*sc),
                new PointF(ox + 21*sc, oy + 15*sc)
            };
            using (var cyanBrush = new SolidBrush(Color.FromArgb(0, 210, 255)))
                g.FillPolygon(cyanBrush, dia);
        }

        private async Task StartInstall()
        {
            if (finished) { Close(); return; }

            installBtn.Enabled = false;
            browseBtn.Enabled = false;
            pathBox.Enabled = false;
            closeBtn.Enabled = false;

            string dir = pathBox.Text.Trim();
            bool desk = chkDesktop.Checked;
            bool start = chkStartMenu.Checked;

            try
            {
                await Task.Run(() =>
                {
                    InstallerCore.Install(dir, desk, start, (pct, msg) =>
                    {
                        if (IsHandleCreated)
                        {
                            BeginInvoke((Action)(() =>
                            {
                                progress.Value = pct;
                                statusLabel.Text = msg;
                            }));
                        }
                    });
                });

                finished = true;
                installBtn.Text = "Finish";
                installBtn.Enabled = true;
                closeBtn.Enabled = true;

                if (chkLaunch.Checked)
                {
                    string exe = Path.Combine(dir, "Moviebox.exe");
                    if (File.Exists(exe))
                        Process.Start(new ProcessStartInfo(exe) { WorkingDirectory = dir, UseShellExecute = true });
                    Close();
                }
            }
            catch (Exception ex)
            {
                MessageBox.Show("Installation failed: " + ex.Message, "Moviebox Setup", MessageBoxButtons.OK, MessageBoxIcon.Error);
                installBtn.Enabled = true;
                browseBtn.Enabled = true;
                pathBox.Enabled = true;
                closeBtn.Enabled = true;
            }
        }
    }
}

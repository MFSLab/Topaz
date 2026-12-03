package com.selekode.topaz.webview;

import com.selekode.topaz.bootstrap.AppDirectories;
import me.friwi.jcefmaven.CefAppBuilder;
import me.friwi.jcefmaven.EnumProgress;
import me.friwi.jcefmaven.IProgressHandler;
import me.friwi.jcefmaven.MavenCefAppHandlerAdapter;
import org.cef.CefApp;
import org.cef.CefClient;
import org.cef.browser.CefBrowser;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

public class TopazWebview {

	public static void main(String[] args) throws Exception {
		System.setProperty("java.awt.headless", "false");
		System.out.println("PROCESS: Initializing Chromium (JCEF)");

		String activePort = System.getProperty("app.active.port", "8080");
		String targetUrl = "http://localhost:" + activePort + "/login";

		// 1. Resolve OS-specific AppData directory for Topaz
		File installDir = new File(AppDirectories.getJcefBundleDirectory());
		File cacheDir = new File(AppDirectories.getJcefCacheDirectory());
		installDir.mkdirs();
		cacheDir.mkdirs();

		BufferedImage appIcon = loadAppIcon();

		// 2. Set up Splash Screen (only shown if JCEF needs to download/extract)
		SplashWindow splash = new SplashWindow(appIcon);

		CefAppBuilder builder = new CefAppBuilder();
		builder.setInstallDir(installDir);
		builder.getCefSettings().root_cache_path = cacheDir.getAbsolutePath();
		builder.getCefSettings().windowless_rendering_enabled = false;

		builder.setProgressHandler(new IProgressHandler() {
			@Override
			public void handleProgress(EnumProgress state, float percent) {
				if (state == EnumProgress.DOWNLOADING || state == EnumProgress.EXTRACTING) {
					splash.showIfNeeded();
					int pct = Math.max(0, Math.min(100, Math.round(percent)));
					String label = (state == EnumProgress.DOWNLOADING)
							? "Descargando librerías adicionales... " + pct + "%"
							: "Extrayendo librerías adicionales... " + pct + "%";
					splash.updateProgress(label, pct, false);
				} else if (state == EnumProgress.INSTALL || state == EnumProgress.INITIALIZING) {
					if (splash.isVisible()) {
						splash.updateProgress("Cargando Topaz...", 100, true);
					}
				} else if (state == EnumProgress.INITIALIZED) {
					splash.close();
				}
			}
		});

		builder.setAppHandler(new MavenCefAppHandlerAdapter() {
			@Override
			public void stateHasChanged(CefApp.CefAppState state) {
				if (state == CefApp.CefAppState.TERMINATED) {
					System.exit(0);
				}
			}
		});

		CefApp cefApp = builder.build();
		splash.close();

		CefClient client = cefApp.createClient();
		CefBrowser browser = client.createBrowser(targetUrl, false, false);

		SwingUtilities.invokeLater(() -> {
			JFrame frame = new JFrame("Topaz");
			frame.setSize(1280, 720);
			frame.setMinimumSize(new Dimension(1010, 600));
			frame.setLocationRelativeTo(null);

			if (appIcon != null) {
				frame.setIconImage(appIcon);
			}

			frame.getContentPane().add(browser.getUIComponent(), BorderLayout.CENTER);
			frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
			frame.addWindowListener(new WindowAdapter() {
				@Override
				public void windowClosing(WindowEvent e) {
					System.out.println("PROCESS: Closing Topaz...");
					CefApp.getInstance().dispose();
					System.exit(0);
				}
			});

			frame.setVisible(true);
			System.out.println("PROCESS: Opened Chromium WebView on " + targetUrl);
		});
	}

	private static BufferedImage loadAppIcon() {
		try (InputStream is = TopazWebview.class.getResourceAsStream("/static/images/topaz-logo.png")) {
			if (is != null) {
				return ImageIO.read(is);
			}
		} catch (Exception ignored) {
		}
		return null;
	}

	/**
	 * Glass splash screen with cross-platform window sizing fixes.
	 */
	private static class SplashWindow {

		// Light theme tokens
		private static final Color L_ACCENT         = new Color(35, 163, 187);
		private static final Color L_TEXT_PRIMARY   = new Color(28, 28, 30);
		private static final Color L_TEXT_SECONDARY = new Color(72, 72, 74);
		private static final Color L_GLASS_BORDER   = new Color(255, 255, 255, 178);

		// Dark theme tokens
		private static final Color D_ACCENT         = new Color(52, 189, 215);
		private static final Color D_TEXT_PRIMARY   = new Color(242, 242, 247);
		private static final Color D_TEXT_SECONDARY = new Color(180, 180, 187);
		private static final Color D_GLASS_BORDER   = new Color(255, 255, 255, 36);

		private static final int ARC            = 22;
		private static final int SHADOW_PAD     = 24;

		// Exact size
		private static final int SPLASH_WIDTH   = 380;
		private static final int SPLASH_HEIGHT  = 260;
		private static final int PROGRESS_WIDTH = 280;

		private final JDialog dialog;
		private final JLabel statusLabel;
		private final GlassProgressBar progressBar;
		private final boolean dark;
		private volatile boolean shown = false;

		private static Font ubuntuBold;
		private static Font ubuntuRegular;

		static {
			ubuntuBold    = loadFont("/fonts/Ubuntu-B.ttf");
			ubuntuRegular = loadFont("/fonts/Ubuntu-R.ttf");
		}

		private static Font loadFont(String path) {
			try (InputStream is = SplashWindow.class.getResourceAsStream(path)) {
				if (is != null) {
					Font f = Font.createFont(Font.TRUETYPE_FONT, is);
					GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
					return f;
				}
			} catch (Exception ignored) {}
			return null;
		}

		private static boolean detectDarkMode() {
			try {
				String appearance = System.getProperty("apple.awt.application.appearance", "");
				if (appearance.toLowerCase().contains("dark")) return true;
				if (!appearance.isEmpty()) return false;
			} catch (Exception ignored) {}

			Color bg = UIManager.getColor("Panel.background");
			if (bg != null) {
				return (bg.getRed() + bg.getGreen() + bg.getBlue()) / 3 < 128;
			}
			return false;
		}

		SplashWindow(BufferedImage icon) {
			this.dark = detectDarkMode();

			Color accent        = dark ? D_ACCENT         : L_ACCENT;
			Color textPrimary   = dark ? D_TEXT_PRIMARY   : L_TEXT_PRIMARY;
			Color textSecondary = dark ? D_TEXT_SECONDARY : L_TEXT_SECONDARY;

			dialog = new JDialog((Frame) null, "Topaz", false);
			dialog.setUndecorated(true);
			dialog.setBackground(new Color(0, 0, 0, 0));
			dialog.setResizable(false);

			// 1. Wrapper uses GridBagLayout. If the OS forces the window to be huge,
			// it perfectly centers the card instead of stretching it.
			JPanel wrapper = new JPanel(new GridBagLayout());
			wrapper.setOpaque(false);
			wrapper.setBackground(new Color(0, 0, 0, 0));

			// 2. Outer panel is strictly sized to prevent shadow distortion
			JPanel outer = new JPanel(new BorderLayout()) {
				@Override
				protected void paintComponent(Graphics g) {
					paintShadow(g, getWidth(), getHeight());
				}
			};
			outer.setOpaque(false);
			outer.setBorder(new EmptyBorder(SHADOW_PAD, SHADOW_PAD, SHADOW_PAD, SHADOW_PAD));
			outer.setPreferredSize(new Dimension(SPLASH_WIDTH, SPLASH_HEIGHT));
			outer.setMinimumSize(new Dimension(SPLASH_WIDTH, SPLASH_HEIGHT));
			outer.setMaximumSize(new Dimension(SPLASH_WIDTH, SPLASH_HEIGHT));

			// 3. Glass Card
			JPanel card = new JPanel() {
				@Override
				protected void paintComponent(Graphics g) {
					paintGlassCard(g, getWidth(), getHeight());
				}
			};
			card.setOpaque(false);
			card.setLayout(new GridBagLayout());
			card.setBorder(new EmptyBorder(24, 32, 24, 32));

			GridBagConstraints gbc = new GridBagConstraints();
			gbc.gridx = 0;
			gbc.gridy = 0;
			gbc.anchor = GridBagConstraints.CENTER;
			gbc.insets = new Insets(0, 0, 12, 0);

			if (icon != null) {
				JLabel logo = new JLabel(scaledIcon(icon, 56));
				card.add(logo, gbc);
				gbc.gridy++;
			}

			JLabel title = new JLabel("Topaz");
			title.setFont(ubuntuBold != null ? ubuntuBold.deriveFont(26f) : new Font("SansSerif", Font.BOLD, 26));
			title.setForeground(textPrimary);
			card.add(title, gbc);
			gbc.gridy++;

			gbc.insets = new Insets(0, 0, 24, 0);

			statusLabel = new JLabel("Preparando espacio de trabajo...");
			statusLabel.setFont(ubuntuRegular != null ? ubuntuRegular.deriveFont(12f) : new Font("SansSerif", Font.PLAIN, 12));
			statusLabel.setForeground(textSecondary);
			card.add(statusLabel, gbc);
			gbc.gridy++;

			gbc.insets = new Insets(0, 0, 0, 0);

			progressBar = new GlassProgressBar(accent, dark);
			progressBar.setPreferredSize(new Dimension(PROGRESS_WIDTH, 6));
			card.add(progressBar, gbc);

			outer.add(card, BorderLayout.CENTER);
			wrapper.add(outer);

			dialog.setContentPane(wrapper);

			dialog.pack();
			dialog.setSize(SPLASH_WIDTH, SPLASH_HEIGHT);
			dialog.setLocationRelativeTo(null);
		}

		void showIfNeeded() {
			if (!shown) {
				shown = true;
				SwingUtilities.invokeLater(() -> {
					dialog.setLocationRelativeTo(null);
					dialog.setVisible(true);

					// 4. The cross-platform fix:
					// Force the window bounds AFTER it becomes visible to override the OS's initial rendering glitch.
					SwingUtilities.invokeLater(() -> {
						dialog.setSize(SPLASH_WIDTH, SPLASH_HEIGHT);
						dialog.setLocationRelativeTo(null);
						dialog.validate();
						dialog.repaint();
					});
				});
			}
		}

		boolean isVisible() { return shown; }

		void updateProgress(String text, int percent, boolean indeterminate) {
			SwingUtilities.invokeLater(() -> {
				statusLabel.setText(text);
				if (indeterminate) {
					progressBar.setIndeterminateMode(true);
				} else {
					progressBar.setIndeterminateMode(false);
					progressBar.setProgress(percent);
				}
			});
		}

		void close() {
			if (shown) {
				shown = false;
				SwingUtilities.invokeLater(() -> {
					progressBar.dispose();
					dialog.dispose();
				});
			}
		}

		private void paintShadow(Graphics g, int w, int h) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

			int cardW = w - 2 * SHADOW_PAD;
			int cardH = h - 2 * SHADOW_PAD;

			Area shadowArea = new Area(new Rectangle(0, 0, w, h));
			shadowArea.subtract(new Area(new RoundRectangle2D.Double(
					SHADOW_PAD, SHADOW_PAD, cardW, cardH, ARC * 2, ARC * 2)));
			g2.clip(shadowArea);

			int layers = 12;
			for (int i = layers; i >= 0; i--) {
				float t = i / (float) layers;
				int spread = Math.round(10 * t);
				int alpha  = Math.round(5 + (1 - t) * 45);
				g2.setColor(new Color(0, 0, 0, alpha));
				g2.fill(new RoundRectangle2D.Double(
						SHADOW_PAD - spread, SHADOW_PAD - spread + 6,
						cardW + 2 * spread, cardH + 2 * spread,
						(ARC + spread) * 2, (ARC + spread) * 2
				));
			}
			g2.dispose();
		}

		private void paintGlassCard(Graphics g, int w, int h) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

			Shape shape = new RoundRectangle2D.Double(0, 0, w, h, ARC * 2, ARC * 2);

			LinearGradientPaint base = new LinearGradientPaint(
					new Point2D.Double(0, 0),
					new Point2D.Double(w * 0.7, h),
					new float[]{0f, 1f},
					dark
							? new Color[]{new Color(60, 64, 78, 210), new Color(28, 30, 38, 190)}
							: new Color[]{new Color(255, 255, 255, 225), new Color(255, 255, 255, 185)}
			);
			g2.setPaint(base);
			g2.fill(shape);

			LinearGradientPaint sheen = new LinearGradientPaint(
					new Point2D.Double(0, 0),
					new Point2D.Double(w, h),
					new float[]{0f, 0.38f, 1f},
					dark
							? new Color[]{new Color(255, 255, 255, 18), new Color(255, 255, 255, 0), new Color(255, 255, 255, 0)}
							: new Color[]{new Color(255, 255, 255, 90), new Color(255, 255, 255, 0), new Color(255, 255, 255, 0)}
			);
			g2.setPaint(sheen);
			g2.fill(shape);

			g2.setColor(dark ? D_GLASS_BORDER : L_GLASS_BORDER);
			g2.setStroke(new BasicStroke(1f));
			g2.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, ARC * 2, ARC * 2));

			g2.setColor(dark ? new Color(255, 255, 255, 55) : new Color(255, 255, 255, 235));
			g2.drawLine(ARC, 1, w - ARC, 1);

			g2.dispose();
		}

		private static ImageIcon scaledIcon(BufferedImage src, int size) {
			BufferedImage dst = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = dst.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.drawImage(src, 0, 0, size, size, null);
			g.dispose();
			return new ImageIcon(dst);
		}

		private static class GlassProgressBar extends JComponent {
			private final Color accent;
			private final Color accentLight;
			private final boolean dark;
			private int value = 0;
			private int max = 100;
			private boolean indeterminate = false;
			private float phase = 0f;
			private Timer timer;

			GlassProgressBar(Color accent, boolean dark) {
				this.accent      = accent;
				this.accentLight = blend(accent, Color.WHITE, 0.35f);
				this.dark        = dark;
				setOpaque(false);
			}

			void setProgress(int v) {
				this.value = Math.max(0, Math.min(max, v));
				repaint();
			}

			void setIndeterminateMode(boolean ind) {
				if (this.indeterminate == ind) return;
				this.indeterminate = ind;
				if (ind) {
					if (timer == null) {
						timer = new Timer(16, e -> {
							phase = (phase + 0.012f) % 1.0f;
							repaint();
						});
						timer.start();
					}
				} else {
					if (timer != null) {
						timer.stop();
						timer = null;
					}
					repaint();
				}
			}

			void dispose() {
				if (timer != null) {
					timer.stop();
					timer = null;
				}
			}

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

				int w = getWidth();
				int h = getHeight();
				int arc = h;

				g2.setColor(dark ? new Color(255, 255, 255, 22) : new Color(0, 0, 0, 20));
				g2.fillRoundRect(0, 0, w, h, arc, arc);
				g2.setColor(dark ? new Color(255, 255, 255, 42) : new Color(0, 0, 0, 28));
				g2.setStroke(new BasicStroke(1f));
				g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);

				Shape clip = new RoundRectangle2D.Double(0, 0, w, h, arc, arc);
				Graphics2D g3 = (Graphics2D) g2.create();
				g3.setClip(clip);

				if (indeterminate) {
					int barW   = Math.max(w / 3, 60);
					int travel = w + barW;
					int x      = (int) (phase * travel) - barW;
					paintFill(g3, x, 0, barW, h);
				} else if (value > 0) {
					int fillW = Math.max(h, (int) ((value / (float) max) * w));
					paintFill(g3, 0, 0, fillW, h);
				}

				g3.dispose();
				g2.dispose();
			}

			private void paintFill(Graphics2D g, int x, int y, int w, int h) {
				if (w <= 0) return;
				LinearGradientPaint paint = new LinearGradientPaint(
						new Point2D.Double(x, 0),
						new Point2D.Double(x + w, 0),
						new float[]{0f, 1f},
						new Color[]{accent, accentLight}
				);
				g.setPaint(paint);
				g.fillRoundRect(x, y, w, h, h, h);
			}

			private static Color blend(Color a, Color b, float t) {
				return new Color(
						Math.round(a.getRed()   + (b.getRed()   - a.getRed())   * t),
						Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
						Math.round(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t)
				);
			}
		}
	}
}
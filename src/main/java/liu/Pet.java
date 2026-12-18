package liu;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.GraphicsDevice.WindowTranslucency;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class Pet extends Core {
   static Path devAssetsDir;
   static Path packDir;
   static int profile = 0;

   Clip clip;
   JWindow window;
   JLabel img = new JLabel();
   JLabel line = new JLabel("", 0);
   Timer clock;
   String[] names;
   Preferences prefs;
   Backend backend;
   ScheduledExecutorService poller;

   double zoom = 1.0;
   String currentKey = "";
   long bubbleUntil;
   String bubbleHtml = "";
   long lastEventId;
   boolean eventsFirstPoll = true;
   final List<String[]> chatHistory = new ArrayList<>();

   @Override
   public Raw read(String name) throws Exception {
      if (packDir != null) {
         Path p = packDir.resolve(name);
         if (Files.isRegularFile(p)) return new Raw(Files.readAllBytes(p), false);
      }
      if (devAssetsDir != null) {
         Path p = devAssetsDir.resolve(name);
         return Files.isRegularFile(p) ? new Raw(Files.readAllBytes(p), false) : null;
      }
      try (java.io.InputStream in = Pet.class.getResourceAsStream("/assets/" + name)) {
         if (in == null) return null;
         return new Raw(in.readAllBytes(), true);
      }
   }

   @Override
   public void play(byte[] wav) {
      if (this.clip != null) {
         this.clip.stop();
         this.clip.close();
         this.clip = null;
      }
      if (wav != null) {
         try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav))) {
            this.clip = AudioSystem.getClip();
            this.clip.open(in);
            this.clip.start();
         } catch (Exception e) {
            System.err.println(e);
         }
      }
   }

   @Override
   public void close() {
      System.exit(0);
   }

   int winW() {
      return (int) Math.round(256 * this.zoom);
   }

   int winH() {
      return (int) Math.round(366 * this.zoom);
   }

   Rectangle screenBounds() {
      return GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
   }

   void openUrl(Component parent, String url, String fallbackMessage) {
      try {
         Desktop.getDesktop().browse(URI.create(url));
      } catch (Exception e) {
         JOptionPane.showInputDialog(parent, fallbackMessage, url, JOptionPane.PLAIN_MESSAGE);
      }
   }

   boolean about(boolean startup) {
      return about(startup, null);
   }

   boolean about(boolean startup, boolean[] hideNextTime) {
      JPanel panel = new JPanel(new BorderLayout(8, 12));
      JTextArea text = new JTextArea(Brand.about());
      text.setEditable(false);
      text.setOpaque(false);
      text.setLineWrap(true);
      text.setWrapStyleWord(true);
      text.setColumns(34);
      text.setRows(8);
      panel.add(text);

      JPanel links = new JPanel(new GridLayout(0, 1, 0, 4));
      JButton site = new JButton("立即前往官网查看更新（" + Brand.site().replaceFirst("^https?://", "") + "） ↗");
      site.setToolTipText(Brand.site());
      site.addActionListener(e -> openUrl(panel, Brand.site(), "复制官网链接到浏览器"));
      links.add(site);

      String[] labels = new String[2];
      labels[0] = Brand.authorName() + " 主页 ↗";
      labels[1] = Brand.characterName() + " 主页 ↗";
      String[] urls = new String[]{Brand.authorUrl(), Brand.characterUrl()};
      for (int i = 0; i < 2; i++) {
         String url = urls[i];
         JButton button = new JButton(labels[i]);
         button.setToolTipText(url);
         button.addActionListener(e -> openUrl(panel, url, "复制链接到浏览器"));
         links.add(button);
         if (i == 0) {
            JButton feedback = new JButton("提建议 / 反馈 Bug ↗");
            feedback.addActionListener(e -> openUrl(panel, Brand.feedbackUrl(), "复制问卷链接到浏览器"));
            links.add(feedback);
         }
      }

      JPanel south = new JPanel(new BorderLayout(0, 8));
      south.add(links, BorderLayout.NORTH);
      JCheckBox hide = null;
      if (startup) {
         hide = new JCheckBox("下次打开不再显示（可在右键「关于」随时查看）", false);
         hide.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
         south.add(hide, BorderLayout.SOUTH);
      }
      panel.add(south, BorderLayout.SOUTH);

      String title = Brand.title() + " v" + Brand.version();
      boolean ok = JOptionPane.showConfirmDialog(this.window, panel, title, startup ? 2 : -1, -1) == 0;
      if (ok && startup && hideNextTime != null && hideNextTime.length > 0) {
         hideNextTime[0] = hide.isSelected();
      }
      return ok;
   }

   JMenuItem actionItem(int row) {
      JMenuItem item = new JMenuItem(this.rows[row][4]);
      item.addActionListener(e -> this.go(row));
      return item;
   }

   void applyZoom() {
      if (this.window == null) return;
      int w = this.winW();
      int h = this.winH();
      this.window.setSize(w, h);
      this.img.setBounds(0, 0, w, h);
      this.line.setBounds((int) Math.round(7 * this.zoom), (int) Math.round(2 * this.zoom),
         (int) Math.round(242 * this.zoom), (int) Math.round(74 * this.zoom));
      float fontSize = (float) Math.max(8.0, Math.min(28.0, 12.0 * this.zoom));
      this.line.setFont(this.line.getFont().deriveFont(fontSize));
      if (!this.currentKey.isEmpty()) {
         this.renderFrame(this.currentKey);
      }
      this.clampToScreen();
   }

   void renderFrame(String key) {
      byte[] png = this.get(key);
      if (this.zoom == 1.0) {
         this.img.setIcon(new ImageIcon(png));
      } else {
         Image raw = new ImageIcon(png).getImage();
         Image scaled = raw.getScaledInstance(this.winW(), this.winH(), Image.SCALE_SMOOTH);
         this.img.setIcon(new ImageIcon(scaled));
      }
   }

   void setZoom(double value) {
      this.zoom = Math.max(0.5, Math.min(2.0, value));
      this.prefs.putDouble("zoom", this.zoom);
      this.applyZoom();
      this.showBubble("画面缩放 " + Math.round(this.zoom * 100) + "%", 1500);
   }

   void resetPosition() {
      this.resetPositionSilent();
      this.savePosition();
      this.showBubble("回来啦～", 1500);
   }

   private void resetPositionSilent() {
      Rectangle screen = this.screenBounds();
      int x = screen.x + screen.width - this.winW() - 9 - 36 * (profile % 5);
      int y = screen.y + screen.height - this.winH() - 8;
      this.window.setLocation(x, y);
   }

   void clampToScreen() {
      if (this.window == null) return;
      Rectangle screen = this.screenBounds();
      Point p = this.window.getLocation();
      int maxX = screen.x + screen.width - this.winW();
      int maxY = screen.y + screen.height - this.winH();
      int x = Math.max(screen.x, Math.min(p.x, maxX));
      int y = Math.max(screen.y, Math.min(p.y, maxY));
      if (x != p.x || y != p.y) this.window.setLocation(x, y);
   }

   void savePosition() {
      if (this.prefs == null || this.window == null) return;
      Point p = this.window.getLocation();
      this.prefs.putInt("posX", p.x);
      this.prefs.putInt("posY", p.y);
      try {
         this.prefs.flush();
      } catch (BackingStoreException ignored) {
      }
   }

   boolean ttsEnabled() {
      return Boolean.parseBoolean(Mod.str("tts.enabled", "true"));
   }

   String htmlBubble(String text) {
      String t = text == null ? "" : text;
      t = t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", " ");
      if (t.length() > 72) t = t.substring(0, 72) + "…";
      StringBuilder b = new StringBuilder("<html><center>");
      for (int i = 0; i < t.length(); i += 16) {
         if (i > 0) b.append("<br>");
         b.append(t, i, Math.min(t.length(), i + 16));
      }
      return b.append("</center></html>").toString();
   }

   void showBubble(String text, long ms) {
      Runnable r = () -> {
         this.bubbleHtml = this.htmlBubble(text);
         this.bubbleUntil = System.currentTimeMillis() + ms;
         this.line.setText(this.bubbleHtml);
         this.line.setVisible(true);
      };
      if (SwingUtilities.isEventDispatchThread()) r.run();
      else SwingUtilities.invokeLater(r);
   }

   void speak(String text) {
      if (!this.ttsEnabled() || text == null || text.isEmpty()) return;
      new Thread(() -> {
         byte[] wav = this.backend.tts(text);
         if (wav != null) SwingUtilities.invokeLater(() -> this.play(wav));
      }, "liushi-tts").start();
   }

   void startChat() {
      String input = (String) JOptionPane.showInputDialog(
         this.window, "想聊点啥？", "和" + Brand.title() + "聊天",
         JOptionPane.PLAIN_MESSAGE, null, null, "");
      if (input == null || input.trim().isEmpty()) return;
      String message = input.trim();
      this.showBubble("让俺想想……", 10000);
      new Thread(() -> {
         String[] reply = this.backend.chat(message, this.chatHistory);
         if (reply == null) {
            this.showBubble("后端没开，俺这会儿说不成话（先运行 ./start-backend.sh）", 7000);
            return;
         }
         if (this.chatHistory.size() >= 20) this.chatHistory.subList(0, 2).clear();
         this.chatHistory.add(new String[]{"user", message});
         this.chatHistory.add(new String[]{"assistant", reply[0]});
         long ms = Math.min(15000L, Math.max(5000L, reply[0].length() * 220L));
         this.showBubble(reply[0], ms);
         this.speak(reply[0]);
      }, "liushi-chat").start();
   }

   void addReminderDialog() {
      String input = (String) JOptionPane.showInputDialog(
         this.window, "格式：HH:MM 内容（每天重复）\n例如：09:30 喝水",
         "添加提醒", JOptionPane.PLAIN_MESSAGE, null, null, "09:30 ");
      if (input == null) return;
      String s = input.trim();
      java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{1,2}):(\\d{2})\\s+(.+)$").matcher(s);
      if (!m.matches()) {
         this.showBubble("格式不对哦，要写成 HH:MM 内容", 4000);
         return;
      }
      int hour = Integer.parseInt(m.group(1));
      int minute = Integer.parseInt(m.group(2));
      if (hour > 23 || minute > 59) {
         this.showBubble("时间超出范围啦", 4000);
         return;
      }
      String time = String.format("%02d:%02d", hour, minute);
      String text = m.group(3).trim();
      this.showBubble("正在记下……", 5000);
      new Thread(() -> {
         boolean ok = this.backend.addReminder(time, text, "daily");
         this.showBubble(ok ? "记下了：每天 " + time + " 提醒你「" + text + "」" : "后端没开，提醒没加上", 6000);
      }, "liushi-add-reminder").start();
   }

   void addTimerDialog() {
      String input = (String) JOptionPane.showInputDialog(
         this.window, "专注多少分钟？（1-240）", "专注计时", JOptionPane.PLAIN_MESSAGE, null, null, "25");
      if (input == null) return;
      int minutes;
      try {
         minutes = Integer.parseInt(input.trim());
      } catch (NumberFormatException e) {
         this.showBubble("要填数字哦", 3000);
         return;
      }
      if (minutes < 1 || minutes > 240) {
         this.showBubble("范围是 1-240 分钟", 3000);
         return;
      }
      int m = minutes;
      this.showBubble("正在启动计时……", 4000);
      new Thread(() -> {
         boolean ok = this.backend.addTimer(m, "专注");
         this.showBubble(ok ? "专注开始，" + m + " 分钟后提醒你" : "后端没开，计时没启动", 5000);
      }, "liushi-add-timer").start();
   }

   List<String> autostartCommand() {
      List<String> cmd = new ArrayList<>();
      String appPath = System.getProperty("jpackage.app-path");
      if (appPath != null && Files.exists(Path.of(appPath))) {
         cmd.add(appPath);
         cmd.add("--autostart");
         return cmd;
      }
      cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
      cmd.add("-Xmx192m");
      cmd.add("-cp");
      cmd.add(System.getProperty("java.class.path"));
      cmd.add("liu.Pet");
      cmd.add("--autostart");
      if (devAssetsDir != null) cmd.add("--assets=" + devAssetsDir);
      if (packDir != null) cmd.add("--pack=" + packDir);
      return cmd;
   }

   void spawnAnother() {
      int next = this.prefs.getInt("nextProfile", 1);
      this.prefs.putInt("nextProfile", next % 8 + 1);
      List<String> cmd = new ArrayList<>();
      String appPath = System.getProperty("jpackage.app-path");
      if (appPath != null && Files.exists(Path.of(appPath))) {
         cmd.add(appPath);
         cmd.add("--autostart");
         cmd.add("--profile=" + next);
      } else {
         cmd.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
         cmd.add("-Xmx192m");
         cmd.add("-cp");
         cmd.add(System.getProperty("java.class.path"));
         cmd.add("liu.Pet");
         cmd.add("--autostart");
         cmd.add("--profile=" + next);
         if (devAssetsDir != null) cmd.add("--assets=" + devAssetsDir);
         if (packDir != null) cmd.add("--pack=" + packDir);
      }
      try {
         new ProcessBuilder(cmd)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start();
         this.showBubble("又喊来一位伙伴～", 2500);
      } catch (Exception e) {
         this.showBubble("叫不来伙伴：" + e.getMessage(), 5000);
      }
   }

   void startPoller() {
      this.poller = Executors.newSingleThreadScheduledExecutor(r -> {
         Thread t = new Thread(r, "liushi-backend-poll");
         t.setDaemon(true);
         return t;
      });
      this.poller.scheduleWithFixedDelay(() -> {
         try {
            Backend.PollResult pr = this.backend.poll(this.lastEventId);
            if (this.eventsFirstPoll) {
               this.eventsFirstPoll = false;
               this.lastEventId = pr.last;
               return;
            }
            if (pr.events.isEmpty()) {
               this.lastEventId = pr.last;
               return;
            }
            this.lastEventId = pr.last;
            for (Backend.Event ev : pr.events) {
               if (ev.text == null || ev.text.isEmpty()) continue;
               this.showBubble(ev.text, 9000);
               this.speak(ev.text);
            }
         } catch (Exception ignored) {
         }
      }, 1, 2, TimeUnit.SECONDS);
   }

   void ui(boolean autostart) throws Exception {
      this.prefs = Preferences.userRoot().node(Brand.prefsNode() + (profile > 0 ? "/p" + profile : ""));
      this.names = Brand.skinNames().split(",");
      this.style = this.prefs.getInt("style", 0) & 3;

      if (!autostart) {
         boolean[] hideNextTime = new boolean[]{false};
         if (!this.prefs.getBoolean("hideStartupNotice", false) && !this.about(true, hideNextTime)) {
            return;
         }

         if (this.prefs.getInt("style", -1) < 0) {
            JPanel picker = new JPanel(new GridLayout(2, 2, 8, 8));
            ButtonGroup group = new ButtonGroup();
            JToggleButton[] buttons = new JToggleButton[4];
            for (int i = 0; i < 4; i++) {
               BufferedImage preview = ImageIO.read(new ByteArrayInputStream(this.get("s" + i + "rest_0")));
               JToggleButton button = buttons[i] = new JToggleButton(
                  this.names[i],
                  new ImageIcon(preview.getSubimage(0, 83, 256, 283).getScaledInstance(128, 142, 4))
               );
               button.setVerticalTextPosition(JButton.BOTTOM);
               button.setHorizontalTextPosition(JButton.CENTER);
               group.add(button);
               picker.add(button);
            }
            buttons[0].setSelected(true);
            if (JOptionPane.showConfirmDialog(null, picker, "选一位柳师陪你", 2, -1) != 0) {
               return;
            }
            for (int i = 0; i < 4; i++) {
               if (buttons[i].isSelected()) this.style = i;
            }
            this.prefs.putInt("style", this.style);
         }

         if (hideNextTime[0]) {
            this.prefs.putBoolean("hideStartupNotice", true);
         }
         this.prefs.putBoolean("welcomeSeen", true);
         try {
            this.prefs.flush();
         } catch (BackingStoreException ignored) {
         }
      }

      this.zoom = Math.max(0.5, Math.min(2.0, this.prefs.getDouble("zoom", 1.0)));
      this.backend = new Backend();

      this.window = new JWindow();
      this.window.setAlwaysOnTop(this.prefs.getBoolean("alwaysOnTop", true));
      this.window.setLayout(null);
      if (this.window.getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(WindowTranslucency.PERPIXEL_TRANSLUCENT)) {
         this.window.setBackground(new Color(0, 0, 0, 0));
      }

      this.line.setBackground(new Color(255, 244, 215));
      this.line.setOpaque(true);
      this.line.setVisible(false);
      this.window.add(this.line);

      this.img.setBounds(0, 0, this.winW(), this.winH());
      this.window.add(this.img);

      int savedX = this.prefs.getInt("posX", Integer.MIN_VALUE);
      int savedY = this.prefs.getInt("posY", Integer.MIN_VALUE);
      this.window.setSize(this.winW(), this.winH());
      if (savedX != Integer.MIN_VALUE && savedY != Integer.MIN_VALUE) {
         this.window.setLocation(savedX, savedY);
         this.clampToScreen();
      } else {
         this.resetPositionSilent();
      }
      this.applyZoom();

      this.init();

      final JPopupMenu popup = new JPopupMenu();
      popup.setLightWeightPopupEnabled(false);
      JMenu styleMenu = new JMenu("切换形象");
      popup.add(styleMenu);
      ButtonGroup styleGroup = new ButtonGroup();
      for (int i = 0; i < 4; i++) {
         final int styleIndex = i;
         JRadioButtonMenuItem item = new JRadioButtonMenuItem(this.names[i], this.style == i);
         styleGroup.add(item);
         styleMenu.add(item);
         item.addActionListener(e -> {
            this.style = styleIndex;
            this.prefs.putInt("style", styleIndex);
            this.go(0);
         });
      }

      String groups = Brand.menuGroups();
      if (!groups.isEmpty()) {
         for (String spec : groups.split(";")) {
            int colon = spec.indexOf(':');
            if (colon <= 0) continue;
            String rangePart = spec.substring(0, colon).trim();
            String title = spec.substring(colon + 1).trim();
            int dash = rangePart.indexOf('-');
            int from, to;
            try {
               from = Integer.parseInt(dash > 0 ? rangePart.substring(0, dash).trim() : rangePart);
               to = dash > 0 ? Integer.parseInt(rangePart.substring(dash + 1).trim()) : from;
            } catch (NumberFormatException e) {
               continue;
            }
            JMenu target = null;
            if (!"@style".equals(title)) {
               target = new JMenu(title);
               popup.add(target);
            }
            for (int i = from; i <= to && i < this.rows.length; i++) {
               if (title.equals("@style")) {
                  styleMenu.add(this.actionItem(i));
               } else {
                  target.add(this.actionItem(i));
               }
            }
         }
      }

      JMenu more = new JMenu("扩展功能");
      more.add("AI 对话...").addActionListener(e -> this.startChat());
      more.add("添加提醒...").addActionListener(e -> this.addReminderDialog());
      more.add("专注计时...").addActionListener(e -> this.addTimerDialog());
      more.addSeparator();
      more.add("放大画面 (+10%)").addActionListener(e -> this.setZoom(this.zoom * 1.1));
      more.add("缩小画面 (-10%)").addActionListener(e -> this.setZoom(this.zoom / 1.1));
      more.add("重置缩放 (100%)").addActionListener(e -> this.setZoom(1.0));
      more.add("窗口归位").addActionListener(e -> this.resetPosition());
      JCheckBoxMenuItem lockItem = new JCheckBoxMenuItem("锁定位置", this.prefs.getBoolean("locked", false));
      lockItem.addActionListener(e -> this.prefs.putBoolean("locked", lockItem.isSelected()));
      more.add(lockItem);
      if (AutoStart.supported()) {
         String label = Brand.prefsNode().replace('/', '.');
         JCheckBoxMenuItem autoItem = new JCheckBoxMenuItem("开机自启（下次登录生效）", AutoStart.isEnabled(label));
         autoItem.addActionListener(e -> {
            boolean ok = AutoStart.setEnabled(autoItem.isSelected(), this.autostartCommand(), label);
            if (!ok) {
               autoItem.setSelected(!autoItem.isSelected());
               this.showBubble("设置开机自启失败", 3000);
            } else {
               this.showBubble(autoItem.isSelected() ? "已开启开机自启" : "已关闭开机自启", 2000);
            }
         });
         more.add(autoItem);
      }
      popup.add(more);

      JCheckBoxMenuItem topItem = new JCheckBoxMenuItem("窗口置顶", this.window.isAlwaysOnTop());
      topItem.addActionListener(e -> {
         boolean top = topItem.isSelected();
         this.window.setAlwaysOnTop(top);
         this.prefs.putBoolean("alwaysOnTop", top);
      });
      popup.add(topItem);
      popup.add("再来一只").addActionListener(e -> this.spawnAnother());

      JCheckBoxMenuItem silentItem = new JCheckBoxMenuItem("只看字幕");
      silentItem.addActionListener(e -> {
         this.silent = silentItem.isSelected();
         if (this.silent) this.play(null);
      });
      popup.add(silentItem);
      popup.add("前往官网查看更新 ↗").addActionListener(e -> openUrl(this.window, Brand.site(), "复制官网链接到浏览器"));
      popup.add("关于" + Brand.title()).addActionListener(e -> this.about(false));
      popup.add("退出").addActionListener(e -> this.go(10));

      MouseHandler mouse = new MouseHandler(popup);
      this.window.addMouseListener(mouse);
      this.window.addMouseMotionListener(mouse);

      this.clock = new Timer(50, e -> {
         String key = this.tick();
         if (key != null && !key.equals(this.currentKey)) {
            this.currentKey = key;
            this.renderFrame(key);
         }
         if (System.currentTimeMillis() < this.bubbleUntil) {
            this.line.setText(this.bubbleHtml);
            this.line.setVisible(true);
         } else if (key != null) {
            this.line.setText("<html><center>" + this.caption + "</center></html>");
            this.line.setVisible(!this.caption.isEmpty());
         }
      });
      this.clock.start();
      this.window.setVisible(true);
      this.startPoller();
   }

   final class MouseHandler extends MouseAdapter {
      final JPopupMenu popup;
      Point press;
      Point pos;
      boolean moved;
      boolean belly;
      int taps;
      final Timer wait = new Timer(340, e -> {
         Pet.this.tap(this.taps, this.belly);
         this.taps = 0;
      });

      MouseHandler(JPopupMenu popup) {
         this.popup = popup;
         this.wait.setRepeats(false);
      }

      @Override
      public void mousePressed(MouseEvent e) {
         this.press = e.getLocationOnScreen();
         this.pos = Pet.this.window.getLocation();
         this.moved = false;
         if (e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e)) {
            this.popup.show(Pet.this.window, e.getX(), e.getY());
            this.moved = true;
         }
      }

      @Override
      public void mouseDragged(MouseEvent e) {
         if (this.press != null && !Pet.this.prefs.getBoolean("locked", false)) {
            Point now = e.getLocationOnScreen();
            if (now.distance(this.press) > 5.0) {
               this.moved = true;
            }
            if (this.moved) {
               Pet.this.window.setLocation(this.pos.x + now.x - this.press.x, this.pos.y + now.y - this.press.y);
            }
         }
      }

      @Override
      public void mouseReleased(MouseEvent e) {
         if (this.moved) {
            Pet.this.savePosition();
            return;
         }
         if (SwingUtilities.isLeftMouseButton(e)) {
            this.belly = e.getY() / Pet.this.zoom > 207 && e.getY() / Pet.this.zoom < 314;
            this.taps++;
            this.wait.restart();
         }
      }
   }

   /** Validates every referenced frame and voice; used by build scripts. */
   static void verify(Pet pet) throws Exception {
      pet.init();
      HashSet<String> keys = new HashSet<>();
      int voices = 0;

      for (String[] row : pet.rows) {
         int frames = Integer.parseInt(row[1]);
         for (int style = 0; style < 4; style++) {
            for (int frame = 0; frame < frames; frame++) {
               String key = frameKey(style, row[0]) + frame;
               if (keys.add(key)) {
                  BufferedImage image = ImageIO.read(new ByteArrayInputStream(pet.get(key)));
                  if (image == null || image.getWidth() != 256 || image.getHeight() != 366 || !image.getColorModel().hasAlpha()) {
                     throw new IOException("bad frame: " + key);
                  }
               }
            }
         }
      }

      for (int i = 0; i < pet.rows.length; i++) {
         if (pet.rows[i][3].equals("1")) {
            AudioSystem.getAudioInputStream(new ByteArrayInputStream(pet.get("v" + i))).close();
            voices++;
         }
      }

      if (pet.read("tea.png") != null) {
         throw new IOException("missing-asset check failed");
      }

      System.out.println("OK: " + keys.size() + " frames, " + voices + " voices, " + pet.rows.length + " entries");
   }

   static void configure(String[] args) {
      String dir = null;
      String pack = null;
      for (String arg : args) {
         if (arg.startsWith("--assets=")) {
            dir = arg.substring("--assets=".length());
         } else if (arg.startsWith("--pack=")) {
            pack = arg.substring("--pack=".length());
         } else if (arg.startsWith("--profile=")) {
            try {
               profile = Math.max(0, Integer.parseInt(arg.substring("--profile=".length())));
            } catch (NumberFormatException ignored) {
            }
         }
      }
      if (dir == null) {
         dir = System.getProperty("liushi.assets", System.getenv("LIUSHI_ASSETS"));
      }
      if (pack == null) {
         pack = System.getProperty("liushi.pack", System.getenv("LIUSHI_PACK"));
      }
      if (dir != null && Files.isDirectory(Path.of(dir))) {
         devAssetsDir = Path.of(dir).toAbsolutePath();
      }
      if (pack != null && Files.isDirectory(Path.of(pack))) {
         packDir = Path.of(pack).toAbsolutePath();
      }
   }

   public static void main(String[] args) throws Exception {
      configure(args);
      if (args.length > 0 && args[0].equals("--verify")) {
         Pet pet = new Pet();
         try {
            verify(pet);
         } catch (Exception e) {
            System.err.println("VERIFY FAILED: " + e);
            e.printStackTrace();
            System.exit(1);
         }
         return;
      }

      SwingUtilities.invokeLater(() -> {
         try {
            Pet pet = new Pet();
            pet.ui(Arrays.asList(args).contains("--autostart"));
         } catch (Exception e) {
            JOptionPane.showMessageDialog(null, e.toString());
            System.exit(1);
         }
      });
   }
}

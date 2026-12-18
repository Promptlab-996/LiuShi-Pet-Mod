package liu;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.GraphicsDevice.WindowTranslucency;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.Arrays;
import java.util.HashSet;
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

public class Pet extends liu.Core {
   Clip clip;
   JWindow window;
   JLabel img = new JLabel();
   JLabel line = new JLabel("", 0);
   Timer clock;
   static final String SITE_URL = "https://liushi.amoe.cc";
   final String[] names = new String[]{"简洁 · 原版", "简洁 · 石头眼镜", "炕上 · 原版", "炕上 · 石头眼镜"};

   @Override
   public InputStream open(String var1) {
      return liu.Pet.class.getResourceAsStream("/assets/" + var1);
   }

   @Override
   public void play(byte[] var1) {
      if (this.clip != null) {
         this.clip.stop();
         this.clip.close();
         this.clip = null;
      }

      if (var1 != null) {
         try (AudioInputStream var2 = AudioSystem.getAudioInputStream(new ByteArrayInputStream(var1))) {
            this.clip = AudioSystem.getClip();
            this.clip.open(var2);
            this.clip.start();
         } catch (Exception var7) {
            System.err.println(var7);
         }
      }
   }

   @Override
   public void close() {
      System.exit(0);
   }

   void openUrl(Component var1, String var2, String var3) {
      try {
         Desktop.getDesktop().browse(URI.create(var2));
      } catch (Exception var5) {
         JOptionPane.showInputDialog(var1, var3, var2);
      }
   }

   boolean about(boolean var1) {
      return this.about(var1, null);
   }

   boolean about(boolean var1, boolean[] var2) {
      JPanel var3 = new JPanel(new BorderLayout(8, 12));
      JTextArea var4 = new JTextArea(
         "★ 官方更新入口：官网查看更新 liushi.amoe.cc\n\n永久免费，仅供个人非商业娱乐。转发或制作教程须注明作者（抖音 @Sovane），禁止盈利或收费转卖。\n软件作者：Sovane（抖音 42859116501） · 形象来源：柳老丝（抖音 Lxf961112），权利归各自权利人。\n操作玩法：点头部听语录 · 点肚子喂油饼 · 三连击大笑 · 右键菜单"
      );
      var4.setEditable(false);
      var4.setOpaque(false);
      var4.setLineWrap(true);
      var4.setWrapStyleWord(true);
      var4.setColumns(34);
      var4.setRows(8);
      var3.add(var4);
      JPanel var5 = new JPanel(new GridLayout(0, 1, 0, 4));
      JButton var6 = new JButton("立即前往官网查看更新（liushi.amoe.cc） ↗");
      var6.setToolTipText("https://liushi.amoe.cc");
      var6.addActionListener(var2x -> this.openUrl(var3, "https://liushi.amoe.cc", "复制官网链接到浏览器"));
      var5.add(var6);
      String[] var7 = new String[]{"作者 @Sovane 主页 ↗", "柳师 @柳老丝 主页 ↗"};
      String[] var8 = new String[]{
         "https://www.douyin.com/user/MS4wLjABAAAAJXb87bVdP1huFye0tasnMP2RoO_EuGyDTz_Mw2q-gDu9jNR4jGvPR8PXbExtKAzA",
         "https://www.douyin.com/user/MS4wLjABAAAA1LYn9_WYaKFrA2pSpHfnpXP0GCHPlBPaJBZ1kEB7YyY"
      };

      for (int var9 = 0; var9 < 2; var9++) {
         String var10 = var8[var9];
         JButton var11 = new JButton(var7[var9]);
         var11.setToolTipText(var10);
         var11.addActionListener(var3x -> this.openUrl(var3, var10, "复制链接到浏览器"));
         var5.add(var11);
         if (var9 == 0) {
            JButton var12 = new JButton("提建议 / 反馈 Bug ↗");
            var12.addActionListener(var2x -> this.openUrl(var3, "https://www.wenjuan.com/s/UZBZJvOMxQZ/", "复制问卷链接到浏览器"));
            var5.add(var12);
         }
      }

      JPanel var13 = new JPanel(new BorderLayout(0, 8));
      var13.add(var5, "North");
      JCheckBox var14 = null;
      if (var1) {
         var14 = new JCheckBox("下次打开不再显示（可在右键「关于」随时查看）", false);
         var14.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
         var13.add(var14, "South");
      }

      var3.add(var13, "South");
      boolean var15 = JOptionPane.showConfirmDialog(this.window, var3, "攒劲阴阳柳师·桌宠版 v1.6.6", var1 ? 2 : -1, -1) == 0;
      if (var15 && var1 && var2 != null && var2.length > 0) {
         var2[0] = var14.isSelected();
      }

      return var15;
   }

   void ui(boolean var1) throws Exception {
      Preferences var2 = Preferences.userRoot().node("com/sovane/liushi");
      this.style = var2.getInt("style", 0) & 3;
      if (!var1) {
         boolean[] var3 = new boolean[]{false};
         if (!var2.getBoolean("hideStartupNotice", false) && !this.about(true, var3)) {
            return;
         }

         if (var2.getInt("style", -1) < 0) {
            JPanel var4 = new JPanel(new GridLayout(2, 2, 8, 8));
            ButtonGroup var5 = new ButtonGroup();
            JToggleButton[] var6 = new JToggleButton[4];

            for (int var7 = 0; var7 < 4; var7++) {
               BufferedImage var8 = ImageIO.read(new ByteArrayInputStream(this.get("s" + var7 + "rest_0")));
               JToggleButton var9 = var6[var7] = new JToggleButton(
                  this.names[var7], new ImageIcon(var8.getSubimage(0, 83, 256, 283).getScaledInstance(128, 142, 4))
               );
               var9.setVerticalTextPosition(3);
               var9.setHorizontalTextPosition(0);
               var5.add(var9);
               var4.add(var9);
            }

            var6[0].setSelected(true);
            if (JOptionPane.showConfirmDialog(null, var4, "选一位柳师陪你", 2, -1) != 0) {
               return;
            }

            for (int var15 = 0; var15 < 4; var15++) {
               if (var6[var15].isSelected()) {
                  this.style = var15;
               }
            }

            var2.putInt("style", this.style);
         }

         if (var3[0]) {
            var2.putBoolean("hideStartupNotice", true);
         }

         var2.putBoolean("welcomeSeen", true);

         try {
            var2.flush();
         } catch (BackingStoreException var10) {
         }
      }

      this.window = new JWindow();
      this.window.setAlwaysOnTop(true);
      this.window.setLayout(null);
      if (this.window.getGraphicsConfiguration().getDevice().isWindowTranslucencySupported(WindowTranslucency.PERPIXEL_TRANSLUCENT)) {
         this.window.setBackground(new Color(0, 0, 0, 0));
      }

      this.window.setSize(256, 366);
      this.line.setBounds(7, 2, 242, 74);
      this.line.setBackground(new Color(255, 244, 215));
      this.line.setOpaque(true);
      this.line.setVisible(false);
      this.window.add(this.line);
      this.img.setBounds(0, 0, 256, 366);
      this.window.add(this.img);
      Rectangle var11 = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
      this.window.setLocation(var11.x + var11.width - 265, var11.y + var11.height - 374);
      this.init();
      final JPopupMenu var12 = new JPopupMenu();
      var12.setLightWeightPopupEnabled(false);
      JMenu var13 = new JMenu("切换形象");
      var12.add(var13);
      ButtonGroup var14 = new ButtonGroup();

      for (int var16 = 0; var16 < 4; var16++) {
         JRadioButtonMenuItem var21 = new JRadioButtonMenuItem(this.names[var16], this.style == var16);
         var14.add(var21);
         var13.add((JMenuItem)var21);
         var21.addActionListener(var3x -> {
            this.style = var16;
            var2.putInt("style", var16);
            this.go(0);
         });
      }

      for (int var17 = 1; var17 < this.rows.length; var17++) {
         if (var17 != 10) {
            int var19 = var17;
            JMenuItem var22 = new JMenuItem(this.rows[var17][4]);
            var22.addActionListener(var2x -> this.go(var19));
            if (var17 >= 60) {
               ((JMenu)var12.getComponent(1)).add(var22);
            } else {
               if (var17 == 1 || var17 == 11 || var17 == 16 || var17 == 22 || var17 == 28 || var17 == 44) {
                  var12.add(
                     new JMenu(var17 == 1 ? "动作" : (var17 == 11 ? "完整语录" : (var17 == 16 ? "吃油饼与说唱" : (var17 == 22 ? "分段语录" : (var17 == 28 ? "短句一" : "短句二")))))
                  );
               }

               ((JMenu)var12.getComponent(var12.getComponentCount() - 1)).add(var22);
            }
         }
      }

      JCheckBoxMenuItem var18 = new JCheckBoxMenuItem("只看字幕");
      var18.addActionListener(var2x -> {
         this.silent = var18.isSelected();
         if (this.silent) {
            this.play(null);
         }
      });
      var12.add(var18);
      var12.add("前往官网查看更新 ↗").addActionListener(var1x -> this.openUrl(this.window, "https://liushi.amoe.cc", "复制官网链接到浏览器"));
      var12.add("关于攒劲阴阳柳师·桌宠版").addActionListener(var1x -> this.about(false));
      var12.add("退出").addActionListener(var1x -> this.go(10));
      MouseAdapter var20 = new MouseAdapter() {
         Point press;
         Point pos;
         boolean moved;
         boolean belly;
         int taps;
         Timer wait = new Timer(340, var1x -> {
            Pet.this.tap(this.taps, this.belly);
            this.taps = 0;
         });

         @Override
         public void mousePressed(MouseEvent var1) {
            this.press = var1.getLocationOnScreen();
            this.pos = Pet.this.window.getLocation();
            this.moved = false;
            if (var1.isPopupTrigger() || SwingUtilities.isRightMouseButton(var1)) {
               var12.show(Pet.this.window, var1.getX(), var1.getY());
               this.moved = true;
            }
         }

         @Override
         public void mouseDragged(MouseEvent var1) {
            if (this.press != null) {
               Point var2x = var1.getLocationOnScreen();
               if (var2x.distance(this.press) > 5.0) {
                  this.moved = true;
               }

               if (this.moved) {
                  Pet.this.window.setLocation(this.pos.x + var2x.x - this.press.x, this.pos.y + var2x.y - this.press.y);
               }
            }
         }

         @Override
         public void mouseReleased(MouseEvent var1) {
            if (!this.moved && SwingUtilities.isLeftMouseButton(var1)) {
               this.belly = var1.getY() > 207 && var1.getY() < 314;
               this.taps++;
               this.wait.setRepeats(false);
               this.wait.restart();
            }
         }
      };
      this.window.addMouseListener(var20);
      this.window.addMouseMotionListener(var20);
      String[] var23 = new String[]{""};
      this.clock = new Timer(50, var2x -> {
         String var3x = this.tick();
         if (var3x != null && !var3x.equals(var23[0])) {
            var23[0] = var3x;
            this.img.setIcon(new ImageIcon(this.get(var3x)));
            this.line.setText("<html><center>" + this.caption + "</center></html>");
            this.line.setVisible(!this.caption.isEmpty());
         }
      });
      this.clock.start();
      this.window.setVisible(true);
   }

   public static void main(String[] var0) throws Exception {
      if (var0.length > 0 && var0[0].equals("--verify")) {
         liu.Pet var1 = new liu.Pet();
         var1.init();
         HashSet var2 = new HashSet();
         int var3 = 0;

         for (String[] var7 : var1.rows) {
            for (int var8 = 0; var8 < 4; var8++) {
               for (int var9 = 0; var9 < Integer.parseInt(var7[1]); var9++) {
                  String var10 = frameKey(var8, var7[0]) + var9;
                  if (var2.add(var10)) {
                     BufferedImage var11 = ImageIO.read(new ByteArrayInputStream(var1.get(var10)));
                     if (var11 == null || var11.getWidth() != 256 || var11.getHeight() != 366 || !var11.getColorModel().hasAlpha()) {
                        throw new IOException(var10);
                     }
                  }
               }
            }
         }

         for (int var12 = 0; var12 < var1.rows.length; var12++) {
            if (var1.rows[var12][3].equals("1")) {
               AudioSystem.getAudioInputStream(new ByteArrayInputStream(var1.get("v" + var12))).close();
               var3++;
            }
         }

         if (var2.size() == 4350 && var3 == 52 && var1.rows.length == 62 && var1.open("tea.png") == null) {
            System.out.println("OK: " + var2.size() + " frames, " + var3 + " voices, " + var1.rows.length + " entries");
         } else {
            throw new IOException();
         }
      } else {
         SwingUtilities.invokeLater(() -> {
            try {
               new liu.Pet().ui(Arrays.asList(var0).contains("--autostart"));
            } catch (Exception var2x) {
               JOptionPane.showMessageDialog(null, var2x.toString());
               System.exit(1);
            }
         });
      }
   }
}

package liu;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

abstract class Core {
   static final String notice = "永久免费，仅供个人非商业娱乐。转发或制作教程须注明作者（抖音 @Sovane），禁止盈利或收费转卖。\n软件作者：Sovane（抖音 42859116501） · 形象来源：柳老丝（抖音 Lxf961112），权利归各自权利人。";
   String[][] rows;
   int id;
   int slot;
   int food;
   long start;
   boolean silent;
   boolean exit;
   String caption = "";
   int style;

   abstract InputStream open(String var1) throws Exception;

   abstract void play(byte[] var1);

   abstract void close();

   byte[] get(String var1) {
      try {
         byte[] var8;
         try (
            InputStream var2 = this.open(var1);
            ByteArrayOutputStream var3 = new ByteArrayOutputStream();
         ) {
            byte[] var4 = new byte[16384];

            int var5;
            while ((var5 = var2.read(var4)) != -1) {
               var3.write(var4, 0, var5);
            }

            byte[] var6 = var3.toByteArray();
            Cipher var7 = Cipher.getInstance("AES/GCM/NoPadding");
            var7.init(2, new SecretKeySpec(liu.Secret.KEY, "AES"), new GCMParameterSpec(128, var6, 0, 12));
            var7.updateAAD(var1.getBytes("UTF-8"));
            var8 = var7.doFinal(var6, 12, var6.length - 12);
         }

         return var8;
      } catch (Exception var13) {
         throw new IllegalStateException("资源校验失败 " + var1, var13);
      }
   }

   void init() throws Exception {
      String[] var1 = new String(this.get("index"), "UTF-8").split("\n");
      this.rows = new String[var1.length][];

      for (int var2 = 0; var2 < var1.length; var2++) {
         this.rows[var2] = var1[var2].split("\t");
      }

      this.go(1);
   }

   void go(int var1) {
      if (!this.exit) {
         this.id = var1;
         this.exit = var1 == 10;
         this.caption = "";
         this.play(!this.silent && this.rows[var1][3].equals("1") ? this.get("v" + var1) : null);
         this.start = System.nanoTime();
      }
   }

   void tap(int var1, boolean var2) {
      this.go(var1 >= 3 ? 9 : (var2 ? 16 + this.food++ % 3 : (Math.random() < 0.18 ? 8 : 28 + (int)(Math.random() * 32.0))));
   }

   static String frameKey(int var0, String var1) {
      switch (var1) {
         case "entry":
         case "tea":
         case "oil":
         case "combo":
         case "eat1":
         case "eat6":
         case "eat7":
         case "kang":
         case "exit":
            var0 &= 1;
         default:
            return "s" + var0 + var1 + "_";
      }
   }

   String tick() {
      long var1 = (System.nanoTime() - this.start) / 1000000L;
      if (var1 >= Integer.parseInt(this.rows[this.id][2])) {
         if (this.exit) {
            this.close();
            return null;
         }

         this.go(this.id == 0 ? new int[]{60, 3, 2, 4, 5, 6, 7}[this.slot++ % 7] : 0);
         var1 = 0L;
      }

      String[] var3 = this.rows[this.id];

      for (int var4 = 5; var4 < var3.length; var4++) {
         int var5 = var3[var4].indexOf(58);
         if (var1 < Integer.parseInt(var3[var4].substring(0, var5))) {
            break;
         }

         this.caption = var3[var4].substring(var5 + 1);
      }

      return frameKey(this.style, var3[0]) + var1 / 100L % Integer.parseInt(var3[1]);
   }
}

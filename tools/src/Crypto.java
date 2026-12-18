import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.jar.*;
import java.util.stream.Stream;
import java.util.zip.*;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/** Asset container tool: encrypt assets into build/liu.jar, or decrypt an existing liu.jar. */
public class Crypto {
    static final byte[] KEY = new byte[]{
        -4, 24, 58, -128, -101, 83, -113, -81, 61, 19, 94, 62, -50, -8, 104, -11,
        -94, 23, 96, 38, -41, 108, 19, 72, 26, -44, 90, 19, 66, -115, 119, 58
    };

    static byte[] encrypt(String name, byte[] plain) throws Exception {
        byte[] nonce = new byte[12];
        new SecureRandom().nextBytes(nonce);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(128, nonce));
        c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        byte[] ct = c.doFinal(plain);
        byte[] out = new byte[12 + ct.length];
        System.arraycopy(nonce, 0, out, 0, 12);
        System.arraycopy(ct, 0, out, 12, ct.length);
        return out;
    }

    static byte[] decrypt(String name, byte[] data) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(128, data, 0, 12));
        c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        return c.doFinal(data, 12, data.length - 12);
    }

    public static void main(String[] args) throws Exception {
        if (args[0].equals("decrypt")) {
            decryptJar(Path.of(args[1]), Path.of(args[2]));
        } else if (args[0].equals("pack")) {
            pack(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]));
        } else {
            System.err.println("usage: Crypto decrypt <jar> <outDir> | pack <assetsDir> <classesDir> <outJar>");
            System.exit(2);
        }
    }

    static void decryptJar(Path jar, Path out) throws Exception {
        Files.createDirectories(out);
        int ok = 0, fail = 0;
        try (ZipFile zf = new ZipFile(jar.toFile())) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                if (!n.startsWith("assets/") || e.isDirectory()) continue;
                String rel = n.substring("assets/".length());
                byte[] enc;
                try (InputStream in = zf.getInputStream(e)) { enc = in.readAllBytes(); }
                try {
                    byte[] plain = decrypt(rel, enc);
                    Path target = out.resolve(rel);
                    Files.createDirectories(target.getParent());
                    Files.write(target, plain);
                    ok++;
                } catch (Exception ex) {
                    fail++;
                    System.err.println("FAIL " + rel + ": " + ex);
                }
            }
        }
        System.out.println("decrypted=" + ok + " failed=" + fail);
        if (fail > 0) System.exit(1);
    }

    static void pack(Path assetsDir, Path classesDir, Path outJar) throws Exception {
        if (Files.exists(outJar)) Files.delete(outJar);
        Files.createDirectories(outJar.toAbsolutePath().getParent());
        Manifest mf = new Manifest();
        mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        mf.getMainAttributes().put(Attributes.Name.MAIN_CLASS, "liu.Pet");
        mf.getMainAttributes().put(new Attributes.Name("Created-By"), "LiuShi-Pet-Dev");

        int assets = 0;
        try (JarOutputStream jos = new JarOutputStream(new BufferedOutputStream(Files.newOutputStream(outJar)), mf)) {
            // classes
            List<Path> classFiles = new ArrayList<>();
            try (Stream<Path> s = Files.walk(classesDir)) {
                s.filter(p -> p.toString().endsWith(".class")).sorted().forEach(classFiles::add);
            }
            for (Path p : classFiles) {
                String entry = classesDir.relativize(p).toString().replace(File.separatorChar, '/');
                jos.putNextEntry(new ZipEntry(entry));
                jos.write(Files.readAllBytes(p));
                jos.closeEntry();
            }
            // encrypted assets
            List<Path> files = new ArrayList<>();
            try (Stream<Path> s = Files.list(assetsDir)) {
                s.filter(Files::isRegularFile).sorted().forEach(files::add);
            }
            for (Path p : files) {
                String name = p.getFileName().toString();
                byte[] enc = encrypt(name, Files.readAllBytes(p));
                jos.putNextEntry(new ZipEntry("assets/" + name));
                jos.write(enc);
                jos.closeEntry();
                assets++;
            }
        }
        System.out.println("packed " + assets + " assets -> " + outJar);
    }
}

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

import org.codehaus.janino.DebuggingInformation;
import org.codehaus.janino.JavaSourceClassLoader;

/**
 * Compiles the mod's loose sources the way Starsector does: through Janino's
 * JavaSourceClassLoader, on demand, with already-compiled API classes resolved
 * by reflection from a parent class loader.
 *
 * Usage: java -cp <janino>:<this> JaninoCheck <parent classpath> <mod root> <source dir>...
 */
public class JaninoCheck {

    public static void main(String[] args) throws Exception {
        List<URL> urls = new ArrayList<URL>();
        for (String p : args[0].split(File.pathSeparator)) {
            if (!p.isEmpty()) urls.add(new File(p).toURI().toURL());
        }
        ClassLoader parent = new URLClassLoader(urls.toArray(new URL[0]), JaninoCheck.class.getClassLoader());
        File modRoot = new File(args[1]);
        JavaSourceClassLoader loader = new JavaSourceClassLoader(
                parent, new File[] {modRoot}, "UTF-8", DebuggingInformation.NONE);

        int ok = 0;
        List<String> failures = new ArrayList<String>();
        for (int i = 2; i < args.length; i++) {
            List<File> files = new ArrayList<File>();
            collect(new File(modRoot, args[i]), files);
            for (File f : files) {
                String rel = modRoot.toURI().relativize(f.toURI()).getPath();
                String className = rel.substring(0, rel.length() - ".java".length()).replace('/', '.');
                try {
                    Class<?> c = loader.loadClass(className);
                    c.getDeclaredMethods(); // force full resolution
                    ok++;
                } catch (Throwable t) {
                    failures.add(className + ": " + t);
                }
            }
        }
        System.out.println("  Janino compiled " + ok + " class(es)");
        if (!failures.isEmpty()) {
            for (String f : failures) System.out.println("  FAIL " + f);
            System.exit(1);
        }
    }

    private static void collect(File dir, List<File> out) {
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File c : children) {
            if (c.isDirectory()) collect(c, out);
            else if (c.getName().endsWith(".java")) out.add(c);
        }
    }
}

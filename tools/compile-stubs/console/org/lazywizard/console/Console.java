package org.lazywizard.console;

/** Compile-only stand-in for Console Commands' Console (the real one is used at runtime). Never packaged. */
public class Console {
    public static void showMessage(Object message) { throw new UnsupportedOperationException(); }
}

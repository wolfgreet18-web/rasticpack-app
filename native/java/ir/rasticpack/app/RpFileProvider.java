package ir.rasticpack.app;

import androidx.core.content.FileProvider;

/** Separate FileProvider subclass so it never clashes with Capacitor's own provider entry. */
public class RpFileProvider extends FileProvider {}

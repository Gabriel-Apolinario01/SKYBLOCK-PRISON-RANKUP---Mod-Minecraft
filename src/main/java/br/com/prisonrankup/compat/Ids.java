package br.com.prisonrankup.compat;

import net.minecraft.resources.Identifier;

/** Stable namespace helpers for the modern Identifier factory API. */
public final class Ids {
    private Ids() {}
    public static Identifier of(String id) { return Identifier.parse(id); }
    public static Identifier of(String namespace,String path) { return Identifier.fromNamespaceAndPath(namespace,path); }
}

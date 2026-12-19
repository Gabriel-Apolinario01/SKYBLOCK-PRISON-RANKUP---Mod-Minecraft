package br.com.prisonrankup.world;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Backup first, then map the old flat SavedData names to 26.2 namespaced files without deleting originals. */
public final class LegacySaveImport {
    private static final Map<String,String> FILES=Map.of(
        "data/prisonrankup_players.dat","dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_players.dat",
        "data/prisonrankup_bosses.dat","dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_bosses.dat",
        "data/prisonrankup/prisonrankup_players.dat","dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_players.dat",
        "data/prisonrankup/prisonrankup_bosses.dat","dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_bosses.dat",
        "dimensions/prisonrankup/prison/data/prisonrankup_world.dat","dimensions/prisonrankup/prison/data/prisonrankup/prisonrankup_world.dat");
    public static void beforeLoad(Path directory) {
        Path root=directory.toAbsolutePath().normalize(),marker=root.resolve("deep-prison-import06.complete");
        // Retained originals are snapshots. Never use them to repair an already migrated world.
        if (Files.isRegularFile(marker)) {
            for (var entry : FILES.entrySet()) {
                Path target = root.resolve(entry.getValue());
                if (!Files.isRegularFile(root.resolve(entry.getKey())) || Files.isRegularFile(target)) continue;
                if (target.endsWith("prisonrankup_players.dat") &&
                    Files.isRegularFile(target.resolveSibling(target.getFileName() + ".backup"))) continue;
                throw new IllegalStateException("Missing migrated Sky Prison data. Restore the world backup: " + target);
            }
            return;
        }
        if (FILES.keySet().stream().noneMatch(p -> Files.isRegularFile(root.resolve(p)))) return;
        Path backup=root.getParent().resolve("prisonrankup-backups").resolve(root.getFileName()+"-before-neoforge06.zip");
        try {
            if(!Files.exists(backup)) {
                Files.createDirectories(backup.getParent());Path partial=backup.resolveSibling(backup.getFileName()+".partial");
                try(var out=new ZipOutputStream(Files.newOutputStream(partial));var paths=Files.walk(root)) {
                    for(Path file:paths.filter(Files::isRegularFile).toList()) {
                        if(file.getFileName().toString().equals("session.lock"))continue;
                        if(Files.isSymbolicLink(file))throw new IOException("Save contains a symbolic link: "+file);
                        out.putNextEntry(new ZipEntry(root.relativize(file).toString().replace('\\','/')));Files.copy(file,out);out.closeEntry();
                    }
                }
                verify(partial);Files.move(partial,backup,StandardCopyOption.ATOMIC_MOVE);
            } else verify(backup);
            for(var entry:FILES.entrySet()) {
                Path source=root.resolve(entry.getKey()),target=root.resolve(entry.getValue());if(!Files.isRegularFile(source))continue;
                if(Files.exists(target)) {if(Files.mismatch(source,target)!=-1)throw new IOException("Both legacy and new data exist and differ: "+target);continue;}
                if (Files.exists(target.resolveSibling(target.getFileName() + ".backup")))
                    throw new IOException("Both legacy data and a recovery checkpoint exist. Restore a consistent world backup: " + target);
                Files.createDirectories(target.getParent());Path pending=target.resolveSibling(target.getFileName()+".importing");
                Files.copy(source,pending,StandardCopyOption.REPLACE_EXISTING);
                if(Files.mismatch(source,pending)!=-1)throw new IOException("Data import verification failed.");
                Files.move(pending,target,StandardCopyOption.ATOMIC_MOVE);
            }
            Files.writeString(marker,"Legacy SavedData copied without deleting its source.\nBackup: "+backup+"\n",StandardOpenOption.CREATE_NEW);
            System.out.println("SKY PRISON 0.6 legacy import backup: "+backup);
        }catch(IOException failure){throw new IllegalStateException("Legacy save import stopped; original data kept. "+failure.getMessage(),failure);}
    }
    private static void verify(Path file)throws IOException {
        try(var zip=new ZipFile(file.toFile())) {
            if(zip.size()==0)throw new IOException("Empty recovery archive.");
            for(var entries=zip.entries();entries.hasMoreElements();) {
                var entry=entries.nextElement();if(entry.isDirectory())continue;
                var crc=new CRC32();long bytes=0;
                try(var input=zip.getInputStream(entry)){byte[] buffer=new byte[65536];for(int n;(n=input.read(buffer))!=-1;){crc.update(buffer,0,n);bytes+=n;}}
                if(bytes!=entry.getSize()||crc.getValue()!=entry.getCrc())throw new IOException("Recovery archive checksum failed: "+entry.getName());
            }
        }
    }
}

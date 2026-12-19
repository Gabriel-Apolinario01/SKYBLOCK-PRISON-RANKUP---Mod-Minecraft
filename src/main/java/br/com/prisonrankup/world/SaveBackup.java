package br.com.prisonrankup.world;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.util.zip.*;

/** Called before levels load. A complete archive, not just a list of overwritten blocks. */
public final class SaveBackup {
    public static void beforeUpgrade(MinecraftServer server){
        Path root=server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path legacy=root.resolve("dimensions/prisonrankup/prison/data/prisonrankup_world.dat");
        if(!Files.isRegularFile(legacy))return;
        Path folder=root.getParent().resolve("prisonrankup-backups");
        Path zip=folder.resolve(root.getFileName()+"-before-deep9.zip");
        if(Files.isRegularFile(zip))return;
        Path pending=folder.resolve(root.getFileName()+"-before-deep9.partial");
        try {
            Files.createDirectories(folder);
            try(var out=new ZipOutputStream(Files.newOutputStream(pending));var paths=Files.walk(root)){
                for(Path file:paths.filter(Files::isRegularFile).toList()){
                    if(file.getFileName().toString().equals("session.lock"))continue;
                    var entry=new ZipEntry(root.relativize(file).toString().replace('\\','/'));
                    out.putNextEntry(entry);Files.copy(file,out);out.closeEntry();
                }
            }
            Files.move(pending,zip,StandardCopyOption.ATOMIC_MOVE);
            System.out.println("Sky Prison revision 9: recoverable save backup: "+zip);
        }catch(java.io.IOException ex){throw new IllegalStateException("Save backup failed; map update stopped. "+pending,ex);}
    }
}

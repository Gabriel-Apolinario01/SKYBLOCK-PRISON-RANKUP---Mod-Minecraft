package br.com.prisonrankup.world;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.zip.ZipFile;
import static org.junit.jupiter.api.Assertions.*;

class LegacySaveImportTest {
    @TempDir Path directory;
    @Test void completedMigrationLeavesMissingPrimaryForTheRecoveryCheckpoint() throws Exception {
        Path world = directory.resolve("already-imported");
        Path original = world.resolve("data/prisonrankup_players.dat");
        Files.createDirectories(original.getParent());
        Files.writeString(original, "old session");
        LegacySaveImport.beforeLoad(world);
        Path primary = world.resolve("dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_players.dat");
        Path backup = primary.resolveSibling(primary.getFileName() + ".backup");
        Files.writeString(backup, "newer checkpoint");
        Files.delete(primary);
        LegacySaveImport.beforeLoad(world);
        assertTrue(Files.notExists(primary), "A retained legacy file must not hide the recovery checkpoint");
        assertEquals("newer checkpoint", Files.readString(backup));
        assertEquals("old session", Files.readString(original));
    }

    @Test void backsUpWholeSaveBeforeExactIdempotentDataCopy() throws Exception {
        Path world=directory.resolve("old-world"),original=world.resolve("data/prisonrankup_players.dat");
        Files.createDirectories(original.getParent());Files.write(original,new byte[]{1,2,3,4});
        Files.createDirectories(world.resolve("region"));Files.writeString(world.resolve("region/r.0.0.mca"),"player builds");
        LegacySaveImport.beforeLoad(world);
        Path target=world.resolve("dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_players.dat");
        assertEquals(-1,Files.mismatch(original,target));
        try(var backup=new ZipFile(directory.resolve("prisonrankup-backups/old-world-before-neoforge06.zip").toFile())) {
            assertNotNull(backup.getEntry("region/r.0.0.mca"));assertNotNull(backup.getEntry("data/prisonrankup_players.dat"));
        }
        Files.writeString(target,"new session progression");LegacySaveImport.beforeLoad(world);
        assertEquals("new session progression",Files.readString(target));assertArrayEquals(new byte[]{1,2,3,4},Files.readAllBytes(original));
    }
    @Test void conflictingUnmarkedDataStopsWithoutOverwritingEitherCopy() throws Exception {
        Path world=directory.resolve("conflict"),original=world.resolve("data/prisonrankup_players.dat"),target=world.resolve("dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_players.dat");
        Files.createDirectories(target.getParent());Files.createDirectories(original.getParent());Files.writeString(original,"old");Files.writeString(target,"new");
        assertThrows(IllegalStateException.class,()->LegacySaveImport.beforeLoad(world));
        assertEquals("old",Files.readString(original));assertEquals("new",Files.readString(target));
        assertFalse(Files.exists(world.resolve("deep-prison-import06.complete")));
    }
}

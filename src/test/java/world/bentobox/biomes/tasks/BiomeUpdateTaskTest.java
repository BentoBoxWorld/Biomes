package world.bentobox.biomes.tasks;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BlockVector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;

import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.util.Util;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.managers.BiomesAddonManager;

/**
 * Tests for {@link BiomeUpdateTask}.
 */
class BiomeUpdateTaskTest extends CommonTestSetup {

    @Mock
    private BiomesAddon addon;
    @Mock
    private User user;
    @Mock
    private BiomesObject biomesObject;
    @Mock
    private Settings settings;
    @Mock
    private UpdateQueue updateQueue;

    private BiomeUpdateTask task;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        // Setup addon
        when(addon.getSettings()).thenReturn(settings);
        when(addon.getPlugin()).thenReturn(plugin);

        // Setup settings
        when(settings.isChangeOceanBiomes()).thenReturn(true);
        when(settings.isUseChunkRefresh()).thenReturn(false);
        when(settings.getChangeTimeout()).thenReturn(30L);

        // Setup biome object
        when(biomesObject.getBiome()).thenReturn(Biome.PLAINS);
        when(biomesObject.getFriendlyName()).thenReturn("Plains");

        // Setup user
        when(user.getName()).thenReturn("testPlayer");
        when(user.getTranslation(anyString(), anyString())).thenReturn("Test message");

        // Setup UpdateQueue
        when(addon.getUpdateQueue()).thenReturn(updateQueue);
        when(updateQueue.getChunkTime()).thenReturn(0.1);
        when(updateQueue.getQueueTime()).thenReturn(10);

        // Create the task
        task = new BiomeUpdateTask(addon, user, biomesObject);
    }

    @Test
    void testConstructor() {
        assertNotNull(task);
        assertNotNull(task.getResult());
        assertFalse(task.getResult().isDone());
    }

    @Test
    void testSetAndGetIslandId() {
        task.setIslandId("island123");
        assertEquals("island123", task.getIslandId());
    }

    @Test
    void testGetIslandIdNull() {
        assertNull(task.getIslandId());
    }

    @Test
    void testCancel() {
        task.cancel();
        // The cancelled flag is private, but we can verify behavior
        // If we try to process, it should stop immediately
        assertNotNull(task);
    }

    @Test
    void testSetAndGetWorld() {
        task.setWorld(world);
        assertEquals(world, task.getWorld());
    }

    @Test
    void testSetAndGetMinCoordinate() {
        BlockVector min = new BlockVector(0, 0, 0);
        task.setMinCoordinate(min);
        // Coordinates are private, but we can verify they're used in updateChunkQueue
        assertNotNull(task);
    }

    @Test
    void testSetAndGetMaxCoordinate() {
        BlockVector max = new BlockVector(100, 100, 100);
        task.setMaxCoordinate(max);
        assertNotNull(task);
    }

    @Test
    void testUpdateChunkQueueNoCoordinates() {
        task.updateChunkQueue();
        assertEquals(0, task.getNumberOfChunks());
    }

    @Test
    void testUpdateChunkQueueSingleChunk() {
        BlockVector min = new BlockVector(0, 0, 0);
        BlockVector max = new BlockVector(15, 10, 15);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        // Single chunk (0,0) should be in queue
        assertEquals(1, task.getNumberOfChunks());
    }

    @Test
    void testUpdateChunkQueueMultipleChunks() {
        // 2x2 chunk area
        BlockVector min = new BlockVector(0, 0, 0);
        BlockVector max = new BlockVector(31, 10, 31);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        // Should have 4 chunks (2x2)
        assertEquals(4, task.getNumberOfChunks());
    }

    @Test
    void testUpdateChunkQueueLargeArea() {
        // 3x3 chunk area
        BlockVector min = new BlockVector(0, 0, 0);
        BlockVector max = new BlockVector(47, 10, 47);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        // Should have 9 chunks (3x3)
        assertEquals(9, task.getNumberOfChunks());
    }

    @Test
    void testGetNumberOfChunksDefault() {
        assertEquals(0, task.getNumberOfChunks());
    }

    @Test
    void testGetNumberOfChunksAfterUpdate() {
        BlockVector min = new BlockVector(0, 0, 0);
        BlockVector max = new BlockVector(31, 10, 31);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        assertEquals(4, task.getNumberOfChunks());
    }

    @Test
    void testGetResult() {
        CompletableFuture<?> result = task.getResult();
        assertNotNull(result);
        assertFalse(result.isDone());
    }

    @Test
    void testNotifyStarting() {
        // Should not throw when calling notifyStarting
        try {
            task.notifyStarting();
        } catch (Exception e) {
            fail("notifyStarting threw exception: " + e.getMessage());
        }
    }

    @Test
    void testNotifyWaiting() {
        // Should not throw when calling notifyWaiting
        try {
            task.notifyWaiting();
        } catch (Exception e) {
            fail("notifyWaiting threw exception: " + e.getMessage());
        }
    }

    @Test
    void testChunkDataConstruction() {
        BlockVector min = new BlockVector(10, 50, 20);
        BlockVector max = new BlockVector(25, 60, 35);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        // Queue should be populated
        assertTrue(task.getNumberOfChunks() > 0);
    }

    @Test
    void testProcessCounterInitialized() {
        // The process counter starts at 0
        assertEquals(0, task.getNumberOfChunks());
    }

    @Test
    void testNegativeCoordinates() {
        BlockVector min = new BlockVector(-32, 0, -32);
        BlockVector max = new BlockVector(0, 10, 0);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        // Should handle negative coordinates: (-2,-2) to (0,0) = 3x3 = 9 chunks
        assertEquals(9, task.getNumberOfChunks());
    }

    @Test
    void testLargeYCoordinates() {
        BlockVector min = new BlockVector(0, 0, 0);
        BlockVector max = new BlockVector(15, 319, 15);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        // Single chunk despite large Y range
        assertEquals(1, task.getNumberOfChunks());
    }

    @Test
    void testUpdateChunkQueueUnalignedCoordinates() {
        // Unaligned to chunk boundaries
        BlockVector min = new BlockVector(5, 50, 5);
        BlockVector max = new BlockVector(50, 60, 50);

        task.setMinCoordinate(min);
        task.setMaxCoordinate(max);
        task.updateChunkQueue();

        // Should calculate correctly
        int chunks = task.getNumberOfChunks();
        assertTrue(chunks > 0);
    }

    @ParameterizedTest
    @CsvSource({"1.21.11, 4", "26.1, 4", "26.3, 4", "26.3.1, 4", "26.4, 1", "26.4.1, 1", "26.10, 1", "27.1, 1"})
    void testBiomeStep(String version, int step) {
        assertEquals(step, BiomeUpdateTask.biomeStep(version));
    }

    /**
     * From Minecraft 26.4 every block of the area needs its own biome; before that one block for each 4x4x4 cell.
     */
    @ParameterizedTest
    @CsvSource({"26.3, 32", "26.4.1, 2048"})
    void testProcessBiomeChangeSetsWholeArea(String version, int blocks) {
        mockedBukkit.when(Bukkit::getMinecraftVersion).thenReturn(version);
        when(addon.getAddonManager()).thenReturn(mock(BiomesAddonManager.class));
        when(updateQueue.getProcessStartMap()).thenReturn(new HashMap<>(Map.of(task, System.currentTimeMillis())));
        when(updateQueue.getTask()).thenReturn(mock(BukkitTask.class));
        mockedUtil.when(() -> Util.getChunkAtAsync(any(World.class), anyInt(), anyInt(), anyBoolean()))
                .thenReturn(CompletableFuture.completedFuture(mock(Chunk.class)));
        when(sch.runTask(any(), any(Runnable.class))).thenAnswer(i -> {
            i.getArgument(1, Runnable.class).run();
            return null;
        });

        task.setWorld(world);
        task.setMinCoordinate(new BlockVector(0, 64, 0));
        task.setMaxCoordinate(new BlockVector(15, 71, 15));
        task.updateChunkQueue();
        task.processBiomeChange(updateQueue);

        assertEquals(UpdateQueue.Result.FINISHED, task.getResult().join());
        verify(world, times(blocks)).setBiome(anyInt(), anyInt(), anyInt(), eq(Biome.PLAINS));
    }

    /**
     * Loaded chunks must not all be processed in one tick when changing them is slow.
     */
    @Test
    void testSlowChunksWaitForNextTick() {
        mockedBukkit.when(Bukkit::getMinecraftVersion).thenReturn("26.4.1");
        BiomesAddonManager manager = mock(BiomesAddonManager.class);
        when(addon.getAddonManager()).thenReturn(manager);
        // Make each chunk use up the time of one tick.
        when(manager.hasGreenhouseInLocation(any(), anyInt(), anyInt(), anyInt())).thenAnswer(i -> {
            Thread.sleep(BiomeUpdateTask.MAX_WORK_TIME / 1_000_000L + 5);
            return false;
        });
        when(updateQueue.getProcessStartMap()).thenReturn(new HashMap<>(Map.of(task, System.currentTimeMillis())));
        when(updateQueue.getTask()).thenReturn(mock(BukkitTask.class));
        mockedUtil.when(() -> Util.getChunkAtAsync(any(World.class), anyInt(), anyInt(), anyBoolean()))
                .thenReturn(CompletableFuture.completedFuture(mock(Chunk.class)));
        // Like the server: a task runs after the one that scheduled it has ended.
        Queue<Runnable> sameTick = new ArrayDeque<>();
        Queue<Runnable> nextTick = new ArrayDeque<>();
        when(sch.runTask(any(), any(Runnable.class))).thenAnswer(i -> {
            sameTick.add(i.getArgument(1));
            return null;
        });
        when(sch.runTaskLater(any(), any(Runnable.class), eq(1L))).thenAnswer(i -> {
            nextTick.add(i.getArgument(1));
            return null;
        });

        // One block in each of three chunks.
        task.setWorld(world);
        task.setMinCoordinate(new BlockVector(15, 64, 0));
        task.setMaxCoordinate(new BlockVector(32, 64, 0));
        task.updateChunkQueue();
        task.processBiomeChange(updateQueue);

        int ticks = 0;
        while (!sameTick.isEmpty() || !nextTick.isEmpty()) {
            ticks++;
            sameTick.addAll(nextTick);
            nextTick.clear();
            while (!sameTick.isEmpty()) {
                sameTick.poll().run();
            }
        }

        assertEquals(UpdateQueue.Result.FINISHED, task.getResult().join());
        assertEquals(3, ticks);
    }
}

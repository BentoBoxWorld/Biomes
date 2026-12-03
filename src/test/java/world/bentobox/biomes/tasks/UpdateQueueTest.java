package world.bentobox.biomes.tasks;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import world.bentobox.bentobox.BentoBox;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.CommonTestSetup;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.tasks.UpdateQueue.Result;

/**
 * Tests for {@link UpdateQueue}.
 */
class UpdateQueueTest extends CommonTestSetup {

    @Mock
    private BiomesAddon addon;
    @Mock
    private BiomeUpdateTask mockTask;
    @Mock
    private BukkitTask bukkitTask;
    @Mock
    private Settings settings;

    private UpdateQueue updateQueue;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        // Setup addon
        when(addon.getSettings()).thenReturn(settings);
        when(addon.isEnabled()).thenReturn(true);
        when(plugin.isEnabled()).thenReturn(true);

        // Setup settings
        when(settings.getConcurrentBiomeUpdates()).thenReturn(2);

        // Setup Bukkit scheduler
        // Use doReturn to avoid ambiguity with overloaded methods
        when(sch.runTaskTimer(any(), any(Runnable.class), anyLong(), anyLong())).thenReturn(bukkitTask);

        // Create the queue
        updateQueue = new UpdateQueue(addon);
    }

    @Test
    void testConstructor() {
        assertNotNull(updateQueue);
        assertNotNull(updateQueue.getProcessQueue());
        assertNotNull(updateQueue.getProcessStartMap());
        assertEquals(0, updateQueue.getProcessQueue().size());
        assertEquals(0, updateQueue.getProcessStartMap().size());
    }

    @Test
    void testAddUpdateTaskToEmptyQueue() {
        when(mockTask.getResult()).thenReturn(new CompletableFuture<>());

        CompletableFuture<Result> result = updateQueue.addUpdateTask(mockTask).toCompletableFuture();

        assertEquals(1, updateQueue.getProcessQueue().size());
        assertTrue(updateQueue.getProcessQueue().contains(mockTask));
        assertNotNull(result);
    }

    @Test
    void testAddUpdateTaskNotifyWaitingWhenFull() {
        when(settings.getConcurrentBiomeUpdates()).thenReturn(1);
        when(mockTask.getResult()).thenReturn(new CompletableFuture<>());

        // Add first task to in-progress
        BiomeUpdateTask task1 = mock(BiomeUpdateTask.class);
        when(task1.getResult()).thenReturn(new CompletableFuture<>());
        updateQueue.getProcessStartMap().put(task1, System.currentTimeMillis());

        // Add second task (should trigger notifyWaiting)
        updateQueue.addUpdateTask(mockTask);

        verify(mockTask).notifyWaiting();
        assertEquals(1, updateQueue.getProcessQueue().size());
    }

    @Test
    void testCancelBiomeUpdatesWithNullIslandId() {
        // Should not throw exception
        updateQueue.cancelBiomeUpdates(null);
        assertEquals(0, updateQueue.getProcessQueue().size());
        assertEquals(0, updateQueue.getProcessStartMap().size());
    }

    @Test
    void testCancelBiomeUpdatesInQueue() {
        when(mockTask.getResult()).thenReturn(new CompletableFuture<>());
        when(mockTask.getIslandId()).thenReturn("island123");

        updateQueue.addUpdateTask(mockTask);
        assertEquals(1, updateQueue.getProcessQueue().size());

        updateQueue.cancelBiomeUpdates("island123");

        assertEquals(0, updateQueue.getProcessQueue().size());
        verify(mockTask).cancel();
    }

    @Test
    void testCancelBiomeUpdatesInProgress() {
        when(mockTask.getResult()).thenReturn(new CompletableFuture<>());
        when(mockTask.getIslandId()).thenReturn("island123");

        updateQueue.getProcessStartMap().put(mockTask, System.currentTimeMillis());

        updateQueue.cancelBiomeUpdates("island123");

        assertEquals(0, updateQueue.getProcessStartMap().size());
        verify(mockTask).cancel();
    }

    @Test
    void testCancelBiomeUpdatesMultipleTasks() {
        BiomeUpdateTask task1 = mock(BiomeUpdateTask.class);
        BiomeUpdateTask task2 = mock(BiomeUpdateTask.class);
        BiomeUpdateTask task3 = mock(BiomeUpdateTask.class);

        when(task1.getResult()).thenReturn(new CompletableFuture<>());
        when(task2.getResult()).thenReturn(new CompletableFuture<>());
        when(task3.getResult()).thenReturn(new CompletableFuture<>());

        when(task1.getIslandId()).thenReturn("island123");
        when(task2.getIslandId()).thenReturn("island123");
        when(task3.getIslandId()).thenReturn("island456");

        updateQueue.addUpdateTask(task1);
        updateQueue.addUpdateTask(task2);
        updateQueue.addUpdateTask(task3);

        updateQueue.cancelBiomeUpdates("island123");

        assertEquals(1, updateQueue.getProcessQueue().size());
        verify(task1).cancel();
        verify(task2).cancel();
        verify(task3, never()).cancel();
    }

    @Test
    void testCancelBiomeUpdatesDifferentIslandId() {
        when(mockTask.getResult()).thenReturn(new CompletableFuture<>());
        when(mockTask.getIslandId()).thenReturn("island123");

        updateQueue.addUpdateTask(mockTask);
        updateQueue.cancelBiomeUpdates("otherIsland");

        assertEquals(1, updateQueue.getProcessQueue().size());
        verify(mockTask, never()).cancel();
    }

    @Test
    void testUpdateTimer() {
        updateQueue.updateTimer(1000, 5);
        // The timer and counter are stored internally but getChunkTime calculates with them
        double chunkTime = updateQueue.getChunkTime();
        assertEquals(0.2, chunkTime, 0.001); // 1000 / 5 / 1000 = 0.2
    }

    @Test
    void testUpdateTimerMultipleCalls() {
        updateQueue.updateTimer(1000, 5);
        updateQueue.updateTimer(2000, 10);

        double chunkTime = updateQueue.getChunkTime();
        assertEquals(0.2, chunkTime, 0.001); // (1000 + 2000) / (5 + 10) / 1000 = 0.2
    }

    @Test
    void testGetChunkTimeDefault() {
        double chunkTime = updateQueue.getChunkTime();
        // Default chunk time is 0.05 seconds when no chunks have been counted
        assertEquals(0.05, chunkTime);
    }

    @Test
    void testGetChunkTimeAfterUpdate() {
        updateQueue.updateTimer(500, 2);
        double chunkTime = updateQueue.getChunkTime();
        assertEquals(0.25, chunkTime, 0.001); // 500 / 2 / 1000 = 0.25
    }

    @Test
    void testGetQueueTimeEmpty() {
        int queueTime = updateQueue.getQueueTime();
        assertEquals(1, queueTime); // Returns 1 when calculation is 0
    }

    @Test
    void testGetQueueTimeWithTasks() {
        when(settings.getConcurrentBiomeUpdates()).thenReturn(1);
        when(mockTask.getResult()).thenReturn(new CompletableFuture<>());
        when(mockTask.getNumberOfChunks()).thenReturn(10);

        updateQueue.updateTimer(500, 2); // chunk time = 0.25
        updateQueue.addUpdateTask(mockTask);

        int queueTime = updateQueue.getQueueTime();
        // time = 10 * 0.25 = 2.5, cast to int = 2
        assertEquals(2, queueTime);
    }

    @Test
    void testGetQueueTimeMultipleTasks() {
        when(settings.getConcurrentBiomeUpdates()).thenReturn(2);

        BiomeUpdateTask task1 = mock(BiomeUpdateTask.class);
        BiomeUpdateTask task2 = mock(BiomeUpdateTask.class);

        when(task1.getResult()).thenReturn(new CompletableFuture<>());
        when(task2.getResult()).thenReturn(new CompletableFuture<>());
        when(task1.getNumberOfChunks()).thenReturn(5);
        when(task2.getNumberOfChunks()).thenReturn(10);

        updateQueue.updateTimer(1000, 4); // chunk time = 0.25
        updateQueue.addUpdateTask(task1);
        updateQueue.addUpdateTask(task2);

        int queueTime = updateQueue.getQueueTime();
        // time = (5 + 10) * 0.25 = 3.75, cast to int = 3
        assertEquals(3, queueTime);
    }

    @Test
    void testGetProcessQueue() {
        assertNotNull(updateQueue.getProcessQueue());
        assertTrue(updateQueue.getProcessQueue().isEmpty());
    }

    @Test
    void testGetProcessStartMap() {
        assertNotNull(updateQueue.getProcessStartMap());
        assertTrue(updateQueue.getProcessStartMap().isEmpty());
    }

    @Test
    void testGetTask() {
        assertNotNull(updateQueue.getTask());
    }
}

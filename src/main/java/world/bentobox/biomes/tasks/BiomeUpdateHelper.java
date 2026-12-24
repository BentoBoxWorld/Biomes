///
// Created by BONNe
// Copyright - 2022
///

package world.bentobox.biomes.tasks;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockVector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.milkbowl.vault.economy.EconomyResponse;
import world.bentobox.bank.BankManager;
import world.bentobox.bank.BankResponse;
import world.bentobox.bank.data.Money;
import world.bentobox.bank.data.TxType;
import world.bentobox.bentobox.api.localization.TextVariables;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.database.objects.Island;
import world.bentobox.bentobox.util.Pair;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.config.Settings.UpdateMode;
import world.bentobox.biomes.database.objects.BiomesIslandDataObject;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.events.BiomeChangedEvent;
import world.bentobox.biomes.events.BiomePreChangeEvent;
import world.bentobox.biomes.managers.BiomesAddonManager;
import world.bentobox.biomes.utils.Constants;
import world.bentobox.biomes.utils.Utils;


/**
 * This class helps to validate if user can change biome. It also calculates how large update must be and calls update
 * task.
 */
public class BiomeUpdateHelper
{
    /**
     * Instantiates a new Biome update helper.
     *
     * @param addon the addon
     * @param callerUser the caller user
     * @param targetUser the target user
     * @param biome the biome
     * @param islandData the island data
     * @param world the world
     * @param updateMode the update mode
     * @param range the range
     * @param notForced the biome change is forced. No withdraws are made.
     */
    public BiomeUpdateHelper(BiomesAddon addon,
        User callerUser,
        User targetUser,
        BiomesObject biome,
        BiomesIslandDataObject islandData,
        World world,
        UpdateMode updateMode,
        int range,
        boolean notForced)
    {
        this.addon = addon;
        this.callerUser = callerUser;
        this.targetUser = targetUser;
        this.islandData = islandData;
        this.biome = biome;
        this.world = world;
        this.updateMode = updateMode;
        this.range = range;
        this.notForced = notForced;

        this.worldProtectionFlag = BiomesAddon.BIOMES_WORLD_PROTECTION.isSetForWorld(this.world);
        // Initialize standing location to be the location of the target user
        this.standingLocation = this.targetUser.getLocation();
    }


    /**
     * This method returns if update tack can be called.
     *
     * @return {@code true} if user can change biome.
     */
    public boolean canChangeBiome()
    {
        // Check if environment is valid.
        if (!this.biome.getEnvironment().equals(World.Environment.NORMAL))
        {
            // Check if nether and the end islands are enabled.
            if ((
                !this.biome.getEnvironment().equals(World.Environment.NETHER) ||
                    !this.addon.getPlugin().getIWM().isNetherGenerate(this.world) ||
                    !this.addon.getPlugin().getIWM().isNetherIslands(this.world)) &&
                (
                    !this.biome.getEnvironment().equals(World.Environment.THE_END) ||
                        !this.addon.getPlugin().getIWM().isEndGenerate(this.world) ||
                        !this.addon.getPlugin().getIWM().isEndIslands(this.world)))
            {
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation("general.errors.wrong-world"));
                return false;
            }
        }

        this.island = this.addon.getIslands().getIsland(this.world, this.targetUser);

        if (this.island == null)
        {
            // User has no island.
            Utils.sendMessage(this.callerUser,
                this.callerUser.getTranslation("general.errors.player-has-no-island"));
            return false;
        }

        if (this.notForced)
        {
            if (!this.biome.getEnvironment().equals(this.callerUser.getWorld().getEnvironment()))
            {
                // User must be in the same environment as biome require.
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation("general.errors.wrong-world"));
                return false;
            }

            if (!this.checkUnlockStatus())
            {
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-unlocked"));
                return false;
            }

            if (!this.checkPurchaseStatus())
            {
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-purchased"));
                return false;
            }

            if (!this.hasPermissionToUpdateMode())
            {
                String missingPermission =
                    this.addon.getPlugin().getIWM().getPermissionPrefix(this.world) + 
                        "biomes.set." + 
                        this.updateMode.name().toLowerCase() +
                        "." + 
                        this.biome.getUniqueId().toLowerCase();
                
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation("general.errors.no-permission",
                        "[permission]",
                        missingPermission));
                return false;
            }

            if (!this.updateMode.equals(UpdateMode.ISLAND) && this.range <= 0)
            {
                // Cannot update negative numbers.

                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "incorrect-range",
                        TextVariables.NUMBER,
                        Integer.toString(this.range)));
                return false;
            }

            if (this.worldProtectionFlag)
            {
                Optional<Island> onIsland =
                    this.addon.getIslands().getIslandAt(this.callerUser.getLocation());

                if (onIsland.isEmpty() || onIsland.get() != this.island)
                {
                    // User is not on his island.
                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation("general.errors.not-on-island"));

                    return false;
                }

                if (!this.island.isAllowed(this.callerUser, BiomesAddon.BIOMES_ISLAND_PROTECTION))
                {
                    // This can be checked only if island exists.

                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation(Constants.ERRORS + "no-rank"));
                    return false;
                }
            }
            else if (this.updateMode.equals(UpdateMode.ISLAND))
            {
                // Island option is not possible for worlds without world protection.
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(BiomesAddon.BIOMES_WORLD_PROTECTION.getHintReference()));
                return false;
            }

            // Init starting location.
            this.standingLocation = this.targetUser.getLocation();
            this.calculateArea();

            // Process biome mode cost
            return switch (this.biome.getCostMode())
                {
                    case PER_BLOCK -> this.checkPerBlockCost();
                    case PER_USAGE -> this.checkPerUsageCost();
                    case STATIC -> this.checkStaticCost();
                };
        }
        else
        {
            if (!this.worldProtectionFlag)
            {
                if (this.updateMode.equals(UpdateMode.ISLAND))
                {
                    // Island option is not possible for worlds without world protection.
                    if (this.callerUser.isPlayer())
                    {
                        Utils.sendMessage(this.callerUser,
                            this.callerUser.getTranslation(BiomesAddon.BIOMES_WORLD_PROTECTION.getHintReference()));
                    }
                    else
                    {
                        this.addon.logWarning("Biome change is not possible with Island mode " +
                            "for this world as BIOMES_WORLD_PROTECTION is disabled!");
                    }

                    return false;
                }
                else
                {
                    if (this.targetUser.isOnline())
                    {
                        this.standingLocation = this.targetUser.getLocation();
                    }
                    else if (this.callerUser.isPlayer())
                    {
                        this.standingLocation = this.callerUser.getLocation();
                    }
                    else
                    {
                        this.addon.logWarning("Target Player is not online. Cannot find biome change location!");
                        return false;
                    }
                }
            }
            else if (this.updateMode.equals(UpdateMode.ISLAND))
            {
                this.standingLocation = this.targetUser.getLocation();
                this.calculateArea();

                // Return false if targeted user has no island.
                return this.addon.getIslands().getIsland(this.world, this.targetUser) != null;
            }
            else if (this.callerUser.isPlayer())
            {
                // Chunk and square based update modes can be called only by player.

                Optional<Island> onIsland =
                    this.addon.getIslands().getIslandAt(this.callerUser.getLocation());

                if (onIsland.isEmpty() || onIsland.get() != this.island)
                {
                    // Admin is not on user island.
                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation(Constants.ERRORS + "admin-not-on-island",
                            "[user]",
                            this.targetUser.getName()));

                    return false;
                }

                // Admin must be located on island to change biome, as his location will be
                // taken for update.
                this.standingLocation = this.callerUser.getLocation();
            }
            else
            {
                // Check if target user is his island.

                Optional<Island> onIsland =
                    this.addon.getIslands().getIslandAt(this.targetUser.getLocation());

                if (onIsland.isEmpty() || onIsland.get() != this.island)
                {
                    // Admin is not on user island.
                    this.addon.logWarning("Biome change for player " + this.targetUser.getName() +
                        " is not possible as he is not on his island!");
                    return false;
                }

                // Init start location
                this.standingLocation = this.targetUser.getLocation();
            }
        }

        // Area can be calculated only when the location from which update starts is known.
        this.calculateArea();
        return true;
    }


    /**
     * Finds the island and the area to update when {@link #canChangeBiome()} was not called first, as when an
     * island changes owner or a request asks to skip the requirement checks.
     *
     * @return the island, or {@code null} if the island or the area cannot be found.
     */
    private @Nullable Island prepareWithoutChecks()
    {
        this.island = this.addon.getIslands().getIsland(this.world, this.targetUser);

        if (this.island == null)
        {
            this.addon.logWarning("Biome change for " + this.targetUser.getName() +
                " is not possible as they have no island!");
            return null;
        }

        if (this.targetUser.isOnline())
        {
            this.standingLocation = this.targetUser.getLocation();
        }
        else if (this.callerUser.isPlayer())
        {
            this.standingLocation = this.callerUser.getLocation();
        }

        // Only island mode in a protected world can work out the area without a location.
        if (this.standingLocation == null &&
            !(this.worldProtectionFlag && this.updateMode.equals(UpdateMode.ISLAND)))
        {
            this.addon.logWarning("Target Player is not online. Cannot find biome change location!");
            this.island = null;
            return null;
        }

        this.calculateArea();
        return this.island;
    }


    /**
     * Aligns the coordinate to the 4x4x4 cells that share a biome. From Minecraft 26.4 each block has its own biome,
     * so there the coordinate is not changed.
     *
     * @param coordinate the coordinate
     * @return the aligned coordinate
     */
    private int alignToBiomeCell(int coordinate)
    {
        return BiomeUpdateTask.biomeStep(Bukkit.getMinecraftVersion()) == 1 ?
            coordinate : Utils.normalizeBy4(coordinate);
    }


    /**
     * This method calculates and sets minimal/maximal coordinates.
     */
    private void calculateArea()
    {
        int minX;
        int minZ;
        int maxX;
        int maxZ;
        int minY;
        int maxY;

        // Limit island update range
        if (this.worldProtectionFlag)
        {
            // This is implemented to fix issue when biome is changed in space between islands. #34

            if (this.addon.getSettings().isUseProtectionRange())
            {
                // Allow go outside island protection range if it is possible.

                minX = this.island.getMinProtectedX();
                minZ = this.island.getMinProtectedZ();

                maxX = this.island.getMaxProtectedX() - 1;
                maxZ = this.island.getMaxProtectedZ() - 1;
            }
            else
            {
                minX = this.island.getMinX();
                minZ = this.island.getMinZ();

                maxX = this.island.getMaxX() - 1;
                maxZ = this.island.getMaxZ() - 1;
            }

            // biome cannot be changed outside island!
            if (this.alignToBiomeCell(minX) < this.island.getMinX())
            {
                minX = this.alignToBiomeCell(minX + 4);
            }

            if (this.alignToBiomeCell(maxX) > this.island.getMaxX())
            {
                maxX = this.alignToBiomeCell(maxX - 4);
            }

            if (this.alignToBiomeCell(minZ) < this.island.getMinZ())
            {
                minZ = this.alignToBiomeCell(minZ + 4);
            }

            if (this.alignToBiomeCell(maxZ) > this.island.getMaxZ())
            {
                maxZ = this.alignToBiomeCell(maxZ - 4);
            }
        }
        else
        {
            // limit by island distance to avoid issues with long updating.
            int range = this.addon.getPlugin().getIWM().getIslandDistance(this.world);

            minX = this.alignToBiomeCell(this.standingLocation.getBlockX() - range);
            minZ = this.alignToBiomeCell(this.standingLocation.getBlockZ() - range);

            maxX = this.alignToBiomeCell(this.standingLocation.getBlockX() + range);
            maxZ = this.alignToBiomeCell(this.standingLocation.getBlockZ() + range);
        }

        switch (this.updateMode)
        {
            case CHUNK -> {
                Chunk chunk = this.standingLocation.getChunk();

                // Limit by the chunk.
                minX = Math.max(minX, (chunk.getX() - (this.range - 1)) << 4);
                maxX = Math.min(maxX, ((chunk.getX() + this.range) << 4) - 1);
                minZ = Math.max(minZ, (chunk.getZ() - (this.range - 1)) << 4);
                maxZ = Math.min(maxZ, ((chunk.getZ() + this.range) << 4) - 1);

                // Select whole island height.
                minY = this.world.getMinHeight();
                maxY = this.world.getMaxHeight();
            }
            case RANGE -> {
                int halfDiameter = this.range / 2;
                int x = this.standingLocation.getBlockX();

                // Calculate X location
                minX = Math.max(minX, this.alignToBiomeCell(x - halfDiameter));
                maxX = Math.min(maxX, this.alignToBiomeCell(x + halfDiameter));

                int z = this.standingLocation.getBlockZ();

                // Calculate Z location
                minZ = Math.max(minZ, this.alignToBiomeCell(z - halfDiameter));
                maxZ = Math.min(maxZ, this.alignToBiomeCell(z + halfDiameter));

                // Calculate Y location
                int y = this.standingLocation.getBlockY();
                minY = Math.max(this.world.getMinHeight(), this.alignToBiomeCell(y - halfDiameter));
                maxY = Math.min(this.world.getMaxHeight(), this.alignToBiomeCell(y + halfDiameter));
            }
            default -> {
                // Select whole island height.
                minY = this.world.getMinHeight();
                maxY = this.world.getMaxHeight();
            }
        }

        this.minCoordinate = new BlockVector(minX, minY, minZ);
        this.maxCoordinate = new BlockVector(maxX, maxY, maxZ);
    }


    /**
     * This method calculates update region and call BiomeUpdateTask to change given biome on island.
     */
    public void updateIslandBiome()
    {
        Island targetIsland = this.island != null ? this.island : this.prepareWithoutChecks();

        if (targetIsland == null)
        {
            return;
        }

        BiomeUpdateTask task = new BiomeUpdateTask(this.addon,
            this.callerUser,
            this.biome);
        task.setIslandId(targetIsland.getUniqueId());

        // Select world depending on environment.

        if (World.Environment.NETHER.equals(this.biome.getEnvironment()))
        {
            task.setWorld(this.addon.getPlugin().getIWM().getNetherWorld(this.world));
        }
        else if (World.Environment.THE_END.equals(this.biome.getEnvironment()))
        {
            task.setWorld(this.addon.getPlugin().getIWM().getEndWorld(this.world));
        }
        else
        {
            task.setWorld(this.world);
        }

        task.setMinCoordinate(this.minCoordinate);
        task.setMaxCoordinate(this.maxCoordinate);

        BiomePreChangeEvent preChangeEvent = new BiomePreChangeEvent(this.biome,
            this.targetUser,
            targetIsland,
            this.minCoordinate,
            this.maxCoordinate);
        Bukkit.getPluginManager().callEvent(preChangeEvent);

        if (preChangeEvent.isCancelled())
        {
            // Other plugin stopped the change. Nothing is taken and nothing is queued.
            return;
        }

        // Take required cost.

        CompletableFuture<Boolean> changeBiomeStage = new CompletableFuture<>();
        changeBiomeStage.thenAccept(runTask -> {
            if (Boolean.TRUE.equals(runTask))
            {
                this.runBiomeChangeTask(task);
            }
        }).exceptionally(error ->
        {
            // Without this, an error while starting the update would be lost.
            this.addon.logError("Could not start the biome change: " + error);
            return null;
        });

        if (this.notForced)
        {
            switch (this.biome.getCostMode())
            {
                case PER_BLOCK -> this.withdrawPerBlock(changeBiomeStage);
                case PER_USAGE -> this.withdrawPerUsage(changeBiomeStage);
                case STATIC -> this.withdrawStatic(changeBiomeStage);
            }
        }
        else
        {
            changeBiomeStage.complete(true);
        }
    }


    /**
     * Run biome change task.
     *
     * @param task the task
     */
    private void runBiomeChangeTask(BiomeUpdateTask task)
    {
        task.updateChunkQueue();

        // The biome set when an island changes owner is not a stored biome and has no ID, so it is not counted.
        if (this.islandData != null && this.biome.getUniqueId() != null)
        {
            // Increase counter.
            this.islandData.increaseBiomeChangeCounter(this.biome);
            this.addon.getAddonManager().saveIslandData(this.islandData);
        }

        this.addon.getUpdateQueue().addUpdateTask(task).thenAccept((result) ->
        {
            switch (result)
            {
                case FINISHED -> {
                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation(Constants.MESSAGES + "update-done",
                            "[biome]", this.biome.getFriendlyName()));

                    this.addon.log(this.callerUser.getName() + " changed biome in loaded chunks to " +
                        this.biome.getFriendlyName() + " from" +
                        " min=" + this.minCoordinate +
                        " max=" + this.maxCoordinate +
                        " while standing on" +
                        " location=" + this.getStandingVector());
                }
                case TIMEOUT -> {
                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation(Constants.ERRORS + "timeout"));

                    this.addon.logWarning(this.callerUser.getName() + " timeout while changing biome to " +
                        this.biome.getFriendlyName() + " from" +
                        " min=" + this.minCoordinate +
                        " max=" + this.maxCoordinate +
                        " while standing on" +
                        " location=" + this.getStandingVector());
                }
                default -> {
                    Utils.sendMessage(this.callerUser, this.callerUser.getTranslation(Constants.ERRORS + "failed"));

                    this.addon.logError(this.callerUser.getName() + " failed to changed biome to " +
                        this.biome.getFriendlyName() + " from" +
                        " min=" + this.minCoordinate +
                        " max=" + this.maxCoordinate +
                        " while standing on" +
                        " location=" + this.getStandingVector());
                }
            }

            Bukkit.getPluginManager().callEvent(new BiomeChangedEvent(this.biome,
                this.targetUser,
                this.island,
                this.minCoordinate,
                this.maxCoordinate,
                result));
        });
    }


    /**
     * Method that takes the cost of changing biome. Items are checked before anything is taken. Then money is
     * taken, and only after the money withdrawal is finished, items are taken on the main thread. If items cannot be
     * taken at that point, the money is given back, so a failed change costs nothing.
     *
     * @param changeBiomeStage the change biome stage
     * @param money the money
     * @param requiredItemList the required item list
     */
    private void withdrawCosts(CompletableFuture<Boolean> changeBiomeStage,
        double money,
        List<Pair<ItemStack, Integer>> requiredItemList)
    {
        if (!this.hasItems(requiredItemList))
        {
            changeBiomeStage.complete(false);
            return;
        }

        if (!this.addon.isEconomyProvided())
        {
            changeBiomeStage.complete(this.withdrawItems(requiredItemList));
            return;
        }

        // Bank completes its future on the database thread. Everything after it must run on the main thread.
        this.withdrawMoney(money).thenAccept(success -> this.runOnMainThread(() ->
        {
            if (!Boolean.TRUE.equals(success))
            {
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "could-not-remove-money"));
                changeBiomeStage.complete(false);
            }
            else if (!this.withdrawItems(requiredItemList))
            {
                // Items are gone while money was taken. Give money back.
                this.depositMoney(money);
                changeBiomeStage.complete(false);
            }
            else
            {
                changeBiomeStage.complete(true);
            }
        }));
    }


    /**
     * Method that withdraws the money for changing biome.
     *
     * @param money the money
     * @return future that is completed with {@code true} if money was taken, {@code false} otherwise.
     */
    private CompletableFuture<Boolean> withdrawMoney(double money)
    {
        if (this.addon.getSettings().isUseBankAccount() && this.addon.isBankProvided())
        {
            BankManager bankManager = this.addon.getBankAddon().getBankManager();
            return bankManager.withdraw(this.callerUser, this.island, new Money(money), TxType.WITHDRAW).
                thenApply(response -> response == BankResponse.SUCCESS).
                exceptionally(error ->
                {
                    // Treat a failed bank call like a refused withdrawal, so the player is told.
                    this.addon.logError("Bank withdrawal failed: " + error.getMessage());
                    return false;
                });
        }
        else
        {
            EconomyResponse withdraw = this.addon.getVaultHook().withdraw(this.callerUser, money);

            if (!withdraw.transactionSuccess())
            {
                // Something went wrong on withdraw.
                this.addon.logError(withdraw.errorMessage);
            }

            return CompletableFuture.completedFuture(withdraw.transactionSuccess());
        }
    }


    /**
     * Method that gives back the money taken for changing biome.
     *
     * @param money the money
     */
    private void depositMoney(double money)
    {
        if (this.addon.getSettings().isUseBankAccount() && this.addon.isBankProvided())
        {
            this.addon.getBankAddon().getBankManager().
                deposit(this.callerUser, this.island, new Money(money), TxType.DEPOSIT);
        }
        else
        {
            this.addon.getVaultHook().deposit(this.callerUser, money);
        }
    }


    /**
     * Method that checks if caller has all required items. Sends a message if items are missing.
     *
     * @param requiredItemList the required item list
     * @return {@code true} if all items are in the inventory, {@code false} otherwise.
     */
    private boolean hasItems(List<Pair<ItemStack, Integer>> requiredItemList)
    {
        if (requiredItemList.isEmpty() || this.callerUser.getPlayer().getGameMode() == GameMode.CREATIVE)
        {
            // No point to check items from creative inventory.
            return true;
        }

        for (Pair<ItemStack, Integer> required : requiredItemList)
        {
            if (!Utils.hasRequiredItem(this.callerUser, required, BiomesAddonManager.NO_META_DATA_SET))
            {
                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "could-not-remove-items"));

                this.addon.logError("Could not remove " + required.getValue() + " of " + required.getKey().getType() +
                    " from player's inventory!");
                return false;
            }
        }

        return true;
    }


    /**
     * Method that withdraws items for changing biome. Items are taken only if all of them are in the inventory.
     * Checking uses the same matching as removing, so removing cannot fall short.
     *
     * @param requiredItemList the required item list
     * @return {@code true} if items were taken, {@code false} otherwise.
     */
    private boolean withdrawItems(List<Pair<ItemStack, Integer>> requiredItemList)
    {
        if (requiredItemList.isEmpty() || this.callerUser.getPlayer().getGameMode() == GameMode.CREATIVE)
        {
            return true;
        }

        if (!this.hasItems(requiredItemList))
        {
            return false;
        }

        for (Pair<ItemStack, Integer> required : requiredItemList)
        {
            int amountToBeRemoved = required.getValue();
            List<ItemStack> itemsInInventory;

            if (BiomesAddonManager.NO_META_DATA_SET.contains(required.getKey().getType()))
            {
                // Use collecting method that ignores item meta.
                itemsInInventory = Arrays.stream(this.callerUser.getInventory().getContents()).
                    filter(Objects::nonNull).
                    filter(i -> i.getType().equals(required.getKey().getType())).
                    collect(Collectors.toList());
            }
            else
            {
                // Use collecting method that compares item meta.
                itemsInInventory = Arrays.stream(this.callerUser.getInventory().getContents()).
                    filter(Objects::nonNull).
                    filter(i -> i.isSimilar(required.getKey())).
                    collect(Collectors.toList());
            }

            for (ItemStack itemStack : itemsInInventory)
            {
                if (amountToBeRemoved > 0)
                {
                    // Remove either the full amount or the remaining amount
                    int removed = Math.min(itemStack.getAmount(), amountToBeRemoved);
                    itemStack.setAmount(itemStack.getAmount() - removed);
                    amountToBeRemoved -= removed;
                }
            }
        }

        return true;
    }


    /**
     * Runs given runnable on the main server thread.
     *
     * @param runnable the runnable
     */
    private void runOnMainThread(Runnable runnable)
    {
        if (Bukkit.isPrimaryThread())
        {
            runnable.run();
        }
        else
        {
            Bukkit.getScheduler().runTask(this.addon.getPlugin(), runnable);
        }
    }


    /**
     * Withdraw per block cost.
     *
     * @param changeBiomeStage the change biome stage
     */
    private void withdrawPerBlock(CompletableFuture<Boolean> changeBiomeStage)
    {
        int blockCount = this.getBlockCount();

        List<Pair<ItemStack, Integer>> scaledCost =
            Utils.groupEqualItems(this.biome.getItemCost(), Collections.emptySet()).stream().
                map(pair -> new Pair<>(pair.getKey(), pair.getValue() * blockCount)).
                toList();

        this.withdrawCosts(changeBiomeStage, this.biome.getCost() * blockCount, scaledCost);
    }


    /**
     * Withdraw per usage cost.
     *
     * @param changeBiomeStage the change biome stage
     */
    private void withdrawPerUsage(CompletableFuture<Boolean> changeBiomeStage)
    {
        double increment = this.getUsageIncrement();

        List<Pair<ItemStack, Integer>> scaledCost =
            Utils.groupEqualItems(this.biome.getItemCost(), Collections.emptySet()).stream().
                map(pair -> new Pair<>(pair.getKey(), pair.getValue() + (int) increment)).
                toList();

        this.withdrawCosts(changeBiomeStage, this.biome.getCost() + increment, scaledCost);
    }


    /**
     * Withdraw static cost.
     *
     * @param changeBiomeStage the change biome stage
     */
    private void withdrawStatic(CompletableFuture<Boolean> changeBiomeStage)
    {
        this.withdrawCosts(changeBiomeStage,
            this.biome.getCost(),
            Utils.groupEqualItems(this.biome.getItemCost(), Collections.emptySet()));
    }


    /**
     * This method checks if given biome object is unlocked for island.
     *
     * @return {@code true} if biomeObject is unlocked, {@code false} otherwise.
     */
    private boolean checkUnlockStatus()
    {
        return this.islandData != null &&
            this.islandData.isUnlocked(this.biome);
    }


    /**
     * This method checks if given biome object is purchased for island.
     *
     * @return {@code true} if biomeObject is unlocked, {@code false} otherwise.
     */
    private boolean checkPurchaseStatus()
    {
        return this.islandData != null &&
            this.addon.getAddonManager().isPurchased(this.islandData, this.biome);
    }


    /**
     * Check static cost of changing biome.
     *
     * @return {@code true} if player has requirements, {@code false} otherwise.
     */
    private boolean checkStaticCost()
    {
        if (this.addon.isEconomyProvided())
        {
            if (this.addon.getSettings().isUseBankAccount() && this.addon.isBankProvided())
            {
                if (this.addon.getBankAddon().getBankManager().getBalance(this.island).getValue() < this.biome.getCost())
                {
                    // Not enough money.
                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation(Constants.ERRORS + "not-enough-money-bank",
                            TextVariables.NUMBER,
                            this.addon.getVaultHook().format(this.biome.getCost())));
                    return false;
                }
            }
            else if (!this.addon.getVaultHook().has(this.callerUser, this.biome.getCost()))
            {
                // Not enough money.

                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-enough-money",
                        TextVariables.NUMBER,
                        this.addon.getVaultHook().format(this.biome.getCost())));
                return false;
            }
        }

        if (!this.biome.getItemCost().isEmpty())
        {
            List<Pair<ItemStack, Integer>> missingItemList = new ArrayList<>();

            Utils.groupEqualItems(this.biome.getItemCost(), Collections.emptySet()).forEach(itemAmountPair ->
            {
                if (!Utils.hasRequiredItem(this.callerUser, itemAmountPair, BiomesAddonManager.NO_META_DATA_SET))
                {
                    missingItemList.add(itemAmountPair);
                }
            });

            if (!missingItemList.isEmpty())
            {
                // Not enough items
                StringBuilder missingItems = new StringBuilder();
                missingItemList.forEach(itemAmountPair -> missingItems.
                    append(itemAmountPair.getValue()).
                    append(" ").
                    append(Utils.prettifyObject(itemAmountPair.getKey(), this.callerUser)).
                    append(" "));

                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-enough-items",
                        "[items]", missingItems.toString()));
                return false;
            }
        }

        return true;
    }


    /**
     * Check per usage cost of changing biome.
     *
     * @return {@code true} if player has requirements, {@code false} otherwise.
     */
    private boolean checkPerUsageCost()
    {
        double increment = this.getUsageIncrement();

        if (this.addon.isEconomyProvided())
        {
            double cost = this.biome.getCost() + increment;

            if (this.addon.getSettings().isUseBankAccount() && this.addon.isBankProvided())
            {
                if (this.addon.getBankAddon().getBankManager().getBalance(this.island).getValue() < cost)
                {
                    // Not enough money.
                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation(Constants.ERRORS + "not-enough-money-bank",
                            TextVariables.NUMBER,
                            this.addon.getVaultHook().format(cost)));
                    return false;
                }
            }
            else if (!this.addon.getVaultHook().has(this.callerUser, cost))
            {
                // Not enough money.

                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-enough-money",
                        TextVariables.NUMBER,
                        this.addon.getVaultHook().format(cost)));
                return false;
            }
        }

        if (!this.biome.getItemCost().isEmpty())
        {
            List<Pair<ItemStack, Integer>> missingItemList = new ArrayList<>();

            Utils.groupEqualItems(this.biome.getItemCost(), Collections.emptySet()).forEach(itemAmountPair ->
            {
                Pair<ItemStack, Integer> adjustedPair = new Pair<>(itemAmountPair.getKey(),
                    itemAmountPair.getValue() + (int) increment);

                if (!Utils.hasRequiredItem(this.callerUser, adjustedPair, Collections.emptySet()))
                {
                    missingItemList.add(adjustedPair);
                }
            });

            if (!missingItemList.isEmpty())
            {
                // Not enough items
                StringBuilder missingItems = new StringBuilder();
                missingItemList.forEach(itemAmountPair -> missingItems.
                    append(itemAmountPair.getValue()).
                    append(" ").
                    append(Utils.prettifyObject(itemAmountPair.getKey(), this.callerUser)).
                    append(" "));

                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-enough-items",
                        "[items]", missingItems.toString()));
                return false;
            }
        }

        return true;
    }


    /**
     * Gets usage increment.
     *
     * @return the usage increment
     */
    private double getUsageIncrement()
    {
        return this.islandData == null ? 0 :
            this.biome.getCostIncrement() * this.islandData.getBiomeChangeCounter(this.biome);
    }


    /**
     * Check per block cost boolean.
     *
     * @return {@code true} if player has requirements, {@code false} otherwise.
     */
    private boolean checkPerBlockCost()
    {
        int blockCount = this.getBlockCount();

        if (this.addon.isEconomyProvided())
        {
            double cost = this.biome.getCost() * blockCount;

            if (this.addon.getSettings().isUseBankAccount() && this.addon.isBankProvided())
            {
                if (this.addon.getBankAddon().getBankManager().getBalance(this.island).getValue() < cost)
                {
                    // Not enough money.
                    Utils.sendMessage(this.callerUser,
                        this.callerUser.getTranslation(Constants.ERRORS + "not-enough-money-bank",
                            TextVariables.NUMBER,
                            this.addon.getVaultHook().format(cost)));
                    return false;
                }
            }
            else if (!this.addon.getVaultHook().has(this.callerUser, cost))
            {
                // Not enough money.

                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-enough-money",
                        TextVariables.NUMBER,
                        this.addon.getVaultHook().format(cost)));
                return false;
            }
        }

        if (!this.biome.getItemCost().isEmpty())
        {
            List<Pair<ItemStack, Integer>> missingItemList = new ArrayList<>();

            Utils.groupEqualItems(this.biome.getItemCost(), Collections.emptySet()).forEach(itemAmountPair ->
            {
                Pair<ItemStack, Integer> itemPair = new Pair<>(itemAmountPair.getKey(),
                    itemAmountPair.getValue() * blockCount);

                if (!Utils.hasRequiredItem(this.callerUser, itemPair, Collections.emptySet()))
                {
                    missingItemList.add(itemPair);
                }
            });

            if (!missingItemList.isEmpty())
            {
                // Not enough items
                StringBuilder missingItems = new StringBuilder();
                missingItemList.forEach(itemStack -> missingItems.
                    append(itemStack.getValue()).
                    append(" ").
                    append(Utils.prettifyObject(itemStack.getKey(), this.callerUser)).
                    append(" "));

                Utils.sendMessage(this.callerUser,
                    this.callerUser.getTranslation(Constants.ERRORS + "not-enough-items",
                        "[items]", missingItems.toString()));
                return false;
            }
        }

        return true;
    }


    /**
     * Gets block count.
     *
     * @return the block count
     */
    private int getBlockCount()
    {
        // Coordinates are inclusive on both ends.
        return (this.maxCoordinate.getBlockX() - this.minCoordinate.getBlockX() + 1) *
            (this.maxCoordinate.getBlockZ() - this.minCoordinate.getBlockZ() + 1) *
            (this.maxCoordinate.getBlockY() - this.minCoordinate.getBlockY() + 1);
    }


    /**
     * Gets standing location as a vector for logging.
     *
     * @return the standing location vector or {@code null} if location is not known.
     */
    private Object getStandingVector()
    {
        return this.standingLocation == null ? null : this.standingLocation.toVector();
    }


    /**
     * This method checks if user has all required permissions.
     *
     * @return true if user has all required permissions, otherwise false.
     */
    private boolean checkPermissions()
    {
        return this.biome.getUnlockPermissions().isEmpty() ||
            this.biome.getUnlockPermissions().stream().allMatch(this.callerUser::hasPermission);
    }


    /**
     * This method returns if the caller user have a permission to change biome with a given update mode for given
     * biomeObject.
     *
     * @return {@code true} if caller has permission to use given update mode on given biomeObject {@code false}
     * otherwise.
     */
    public boolean hasPermissionToUpdateMode()
    {
        // TODO: probably passing permission string to helper would be more efficient.
        return Utils.hasUserUpdateModePermission(this.callerUser,
            this.addon.getPlugin().getIWM().getPermissionPrefix(this.world),
            this.updateMode,
            this.biome.getUniqueId());
    }


    // ---------------------------------------------------------------------
    // Section: Variables
    // ---------------------------------------------------------------------


    /**
     * This variable stores caller addon.
     */
    private final BiomesAddon addon;

    /**
     * This variable stores User that calls update.
     */
    private final User callerUser;

    /**
     * This variable stores User that is targeted by update.
     */
    private final User targetUser;

    /**
     * IslandDataObject that stores island related data.
     */
    private final BiomesIslandDataObject islandData;

    /**
     * This variable stores BiomesObject that must be applied.
     */
    private final BiomesObject biome;

    /**
     * This variable stores update mode.
     */
    private final UpdateMode updateMode;

    /**
     * This variable stores how large update region must be.
     */
    private final int range;

    /**
     * This variable stores update world.
     */
    private final World world;

    /**
     * This variable stores if biome change is forced or not.
     * Forced change does skip unlocks, purchases and monetary settings.
     */
    private final boolean notForced;

    /**
     * This variable stores if world protection flag is enabled. Avoids checking it each time as flag will not change
     * its value while updating.
     */
    private final boolean worldProtectionFlag;

    /**
     * The Island.
     */
    private Island island;

    /**
     * This variable holds from which location Update process should start.
     */
    private Location standingLocation;

    /**
     * This variable stores minCoordinate for area where biome is changed.
     */
    private BlockVector minCoordinate;

    /**
     * This variable stores maxCoordinate for area where biome is changed.
     */
    private BlockVector maxCoordinate;
}

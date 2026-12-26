///
// Created by BONNe
// Copyright - 2022
///

package world.bentobox.biomes.handlers;


import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.World;

import world.bentobox.bentobox.api.addons.request.AddonRequestHandler;
import world.bentobox.bentobox.api.user.User;
import world.bentobox.bentobox.util.Util;
import world.bentobox.biomes.BiomesAddon;
import world.bentobox.biomes.config.Settings;
import world.bentobox.biomes.database.objects.BiomesObject;
import world.bentobox.biomes.tasks.BiomeUpdateHelper;


/**
 * This Request Handler returns if requested inputdata can be enough to change biome.
 */
public class ChangeBiomeRequestHandler extends AddonRequestHandler
{
    /**
     * Constructor creates a new ChangeBiomeRequestHandler instance.
     *
     * @param addon of type ChallengesAddon
     */
    public ChangeBiomeRequestHandler(BiomesAddon addon)
    {
        super("biome-request-change");
        this.addon = addon;
    }


    /**
     * Handle object.
     *
     * @param metaData Required meta data.
     * @return Set of strings that contains completed challenges.
     * @see AddonRequestHandler#handle(Map AddonRequestHandler AddonRequestHandler#handle(Map
     * AddonRequestHandlerhandleMapltString,Objectgt)
     */
    @Override
    public Object handle(Map<String, Object> metaData)
    {
		/*
            What we need in the metaData:
            	0. "player" -> UUID that represents targeted player UUID.
				1. "world-name" -> String that represents world name where biome must be changed
				2. "biomeId" -> String that represents biome unique ID.
			What you can specify more in metaData:
				0. "updateMode" -> String that represents how biome is necessary to be changed.
				1. "range" -> Integer that represents range of biome update change.
				2. "checkRequirements" -> Boolean that represents if requirements must be checked or not. By default it is true.
				3. "withdraw" -> Boolean that indicates that money will be withdraw from players account. By default it is true.
            What we will return:
            	- Map that contains:
            	  1. key "status" which is boolean that indicate if biome change was successful.
            	  2. key "reason" which is string that returns errror message.
         */


        if (metaData == null || metaData.isEmpty())
        {
            return result(false, "Given MetaData map is not defined!");
        }

        if (!(metaData.get(WORLD_NAME) instanceof String worldName) || Bukkit.getWorld(worldName) == null)
        {
            return result(false, "Missing 'world-name' or it is not valid!");
        }

        if (!(metaData.get(PLAYER) instanceof UUID player))
        {
            return result(false, "Missing 'player' or it is not valid!");
        }

        BiomesObject biome = metaData.get(BIOME_ID) instanceof String biomeId ?
            this.addon.getAddonManager().getBiomeByID(biomeId) : null;

        if (biome == null)
        {
            return result(false, "Missing 'biomeId' or it is not valid!");
        }

        World world = Util.getWorld(Bukkit.getWorld(worldName));
        User user = User.getInstance(player);

        BiomeUpdateHelper helper = new BiomeUpdateHelper(this.addon,
            user,
            user,
            biome,
            this.addon.getAddonManager().getIslandData(world, user),
            world,
            this.getUpdateMode(metaData),
            metaData.get(RANGE) instanceof Integer range ? range : this.addon.getSettings().getDefaultSize(),
            isNotDisabled(metaData, WITHDRAW));

        if (!isNotDisabled(metaData, CHECK_REQ))
        {
            helper.updateIslandBiome();
            return result(true, "Biome is updated by skipping all requirements!");
        }

        if (helper.canChangeBiome())
        {
            helper.updateIslandBiome();
            return result(true, "Biome is updated by checking all requirements!");
        }

        return result(false, "Player does not met requirements for biome changing!");
    }


    /**
     * Gets the requested update mode.
     *
     * @param metaData the request data
     * @return the requested mode, or the default mode if it is missing or not valid.
     */
    private Settings.UpdateMode getUpdateMode(Map<String, Object> metaData)
    {
        Settings.UpdateMode mode = metaData.get(UPDATE_MODE) instanceof String name ?
            Settings.UpdateMode.getMode(name) : null;

        return mode == null ? this.addon.getSettings().getDefaultMode() : mode;
    }


    /**
     * Reads an option that is on by default.
     *
     * @param metaData the request data
     * @param key the key of the option
     * @return {@code false} only if the option is set to {@code false}.
     */
    private static boolean isNotDisabled(Map<String, Object> metaData, String key)
    {
        return !Boolean.FALSE.equals(metaData.get(key));
    }


    /**
     * Creates the answer to the request.
     *
     * @param status {@code true} if the biome change was started
     * @param reason the explanation of the status
     * @return map with the status and the reason.
     */
    private static Map<String, Object> result(boolean status, String reason)
    {
        Map<String, Object> returnMap = HashMap.newHashMap(2);
        returnMap.put(STATUS, status);
        returnMap.put(REASON, reason);
        return returnMap;
    }


    /**
     * Variable stores biomes addon.
     */
    private final BiomesAddon addon;

    /**
     * The constant STATUS.
     */
    private static final String STATUS = "status";

    /**
     * The constant REASON.
     */
    private static final String REASON = "reason";

    /**
     * The constant WORLD_NAME.
     */
    private static final String WORLD_NAME = "world-name";

    /**
     * The constant PLAYER.
     */
    private static final String PLAYER = "player";

    /**
     * The constant BIOME_ID.
     */
    private static final String BIOME_ID = "biomeId";

    /**
     * The constant UPDATE_MODE.
     */
    private static final String UPDATE_MODE = "updateMode";

    /**
     * The constant RANGE.
     */
    private static final String RANGE = "range";

    /**
     * The constant CHECK_REQ.
     */
    private static final String CHECK_REQ = "checkRequirements";

    /**
     * The constant WITHDRAW.
     */
    private static final String WITHDRAW = "withdraw";
}

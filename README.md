# Biomes Addon

<!-- BentoBox stats badges: https://download.bentobox.world/admin (Badges tab) -->
[![Servers](https://download.bentobox.world/badge/Biomes/servers.svg)](https://download.bentobox.world/) [![Popularity](https://download.bentobox.world/badge/Biomes/rank.svg)](https://download.bentobox.world/) [![Downloads](https://download.bentobox.world/badge/Biomes/downloads.svg)](https://download.bentobox.world/) [![Minecraft](https://download.bentobox.world/badge/Biomes/mc.svg)](https://download.bentobox.world/)

[![Discord](https://discord.com/api/guilds/272499714048524288/widget.png?style=shield)](https://discord.bentobox.world)
[![Build Status](https://ci.codemc.io/buildStatus/icon?job=BentoBoxWorld/Biomes)](https://ci.codemc.io/job/BentoBoxWorld/job/Biomes/)

Biomes addon for SkyBlock, SkyGrid, CaveBlock and AcidIsland. It allows island biome changing.

## Where to find

Download the latest release from the BentoBox Downloads site (https://download.bentobox.world) or 
you can try **snapshot builds** where you can check and test new features that will be implemented in next release from [Jenkins Server](https://ci.bentobox.world/Biomes/lastStableBuild/).

If you like this addon but something is missing or is not working as you want, you can always submit an [Issue request](https://github.com/BentoBoxWorld/Biomes/issues) or get a support in Discord [BentoBox ![icon](https://avatars2.githubusercontent.com/u/41555324?s=15&v=4)](https://discord.gg/JgWKvR)

More information about the Biomes Addon you can find here: [Wiki Biomes](https://docs.bentobox.world/en/latest/addons/Biomes/)

## Translations

As most of BentoBox projects, Biomes Addon is translatable in any language. Everyone can contribute, and translate some parts of the addon in their language via [GitLocalize](https://gitlocalize.com/repo/2894).
If your language is not in the list, please contact to developers via Discord and it will be added there.

## How to use

1. Place the addon jar in the addons folder of the BentoBox plugin
2. Restart the server
3. The addon will create a data folder and inside the folder will be a *config.yml* and an example *biomesTemplate.yml*
4. Edit the config.yml and *biomesTemplate.yml* files how you want. The *biomesTemplate.yml* is for importing only.
5. Restart the server

## Config.yml

After the addon is successful installed, it will create a config.yml file. Every option in this file comes with comments.
Please check the file for more information.
Most options are also editable admin via commands.

## Biomes.yml

This file contains all necessary information about default biomes. 
If you change values in biomes.yml, then to apply them, you must run **/bsb biomes import** or **/acid biomes import**.

If you want to force an overwrite of the biomes via an import, add the **overwrite** option to the end of the import command.
Note that you must import biomes into both BSkyBlock and AcidIsland separately.

### Translated templates

Biome names and descriptions are stored in the database when they are imported, so every player sees them in the
language of the template that was imported. Translated copies of the default template are saved into the addon's
data folder (`plugins/BentoBox/addons/Biomes/`) on startup. Existing files are never overwritten, so your edits are kept:

| Language | File |
|----------|------|
| Deutsch | `biomesTemplate_de.yml` |
| Español | `biomesTemplate_es.yml` |
| Français | `biomesTemplate_fr.yml` |
| Italiano | `biomesTemplate_it.yml` |
| 日本語 | `biomesTemplate_ja.yml` |
| 한국어 | `biomesTemplate_ko.yml` |
| 文言 | `biomesTemplate_lzh.yml` |
| Nederlands | `biomesTemplate_nl.yml` |
| Português (Brasil) | `biomesTemplate_pt-BR.yml` |
| Русский | `biomesTemplate_ru.yml` |
| ไทย | `biomesTemplate_th.yml` |
| Українська | `biomesTemplate_uk.yml` |
| 简体中文 | `biomesTemplate_zh.yml` |

They have the same biomes, unlock levels, costs and bundles as `biomesTemplate.yml`; biome names use the official
in-game translations. To use one, open the admin panel (`/[admin command] biomes`), choose **Import Template** and
click the template you want. The panel shows each template's language. Or run
`/[admin command] biomes import biomesTemplate_<lang>`. Importing replaces the game mode's existing biomes.

Biomes that are already set up are not changed automatically. On a new server, the English `biomesTemplate.yml` is
imported by default; to start in another language, replace its contents with a translated template before the first start.

## User commands

Users can access to biomes addon commands with `/[gamemode] biomes` command. By default for BSkyBlock it is **/island biomes**, for AcidIsland - **/ai biomes**, for CaveBlock - **/cave biomes**, for SkyGrid - **/sg biomes**.

* `/is biomes`: This method opens GUI that allows to change biome on User island.
* `/is biomes help`: Show help for all the commands
* `/is biomes buy <biome>`: This command allows to buy given biome.
* `/is biomes set <biome> [<type>] [<size>]`: This command allows to change biome on island without opening GUI. If prarameters < type> and < size> are not provided, command uses default values from addon config.

## Admin commands

There are a few admin commands and more being written. The main biomes admin command is **/bsb biomes**, **/cba biomes**, **/sgadmin biomes** & **/acid biomes**. Use 

* `/bsbadmin biomes`: To open Admin GUI. 
* `/bsbadmin biomes help` : Show help for all the commands
* `/bsbadmin biomes import <file>`: import biomes from biomes.yml
* `/bsbadmin biomes set <player> <biome> [<type>] [<size>]`: This command works the same as user biome set command, but it is necessary to provide also player, which island biome will be updated.
* `/bsbadmin biomes unlock <player> <biome> [true]`: This command unlocks passed biome to a player island..

## Permissions

`{GameModePrefix}` is permission prefix for each Game Mode addon. F.e. BSkyBlock addon permission prefix is 'bskyblock' but AcidIsland permission prefix is 'acidisland'.

###### User permissions:
- `{GameModePrefix}.biomes`: player can use biomes command that opens GUI.
- `{GameModePrefix}.biomes.buy`: player can use biomes buy command.
- `{GameModePrefix}.biomes.set`: player can use biomes set command.

###### Admin permissions:
- `{GameModePrefix}.admin.biomes`: player can use admin biomes command that opens GUI.

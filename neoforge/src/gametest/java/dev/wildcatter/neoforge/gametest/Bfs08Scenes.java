package dev.wildcatter.neoforge.gametest;

import static dev.wildcatter.neoforge.gametest.GridSceneKit.check;
import static dev.wildcatter.neoforge.gametest.GridSceneKit.log;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Built From Scratch, episode 8 "Acid, salt and coke" (Chemicals and metals, first half: the scintillometer, the acid plant, Frasch
 * sulfur, chlor-alkali, coke ovens, ammonia; Oil and gas: oil mud): the proof that what the episode films works in normal play.
 * <ul>
 * <li>{@code bfs08_recipes}: every grid the narration describes crafts what it says.</li>
 * </ul>
 */
final class Bfs08Scenes {
	private Bfs08Scenes() {
	}

	static Map<String, Consumer<GameTestHelper>> scenes() {
		Map<String, Consumer<GameTestHelper>> out = new LinkedHashMap<>();
		out.put("bfs08_recipes", Bfs08Scenes::recipes);
		return out;
	}

	static void recipes(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		String st = "wildcatter:steel_ingot", gl = "wildcatter:gas_line";
		Object[][] cases = {
				{"wildcatter:scintillometer", Bfs04Scenes.grid(new String[] {"igi", "rcr", "iii"}, 'i', Items.IRON_INGOT, 'g', Items.GLASS, 'r', Items.REDSTONE, 'c', Items.AMETHYST_SHARD)},
				{"wildcatter:sulfur_furnace", Bfs04Scenes.grid(new String[] {"bbb", "pfb", "bbb"}, 'b', Items.BRICKS, 'p', gl, 'f', Items.BLAST_FURNACE)},
				{"wildcatter:converter", Bfs04Scenes.grid(new String[] {"bpb", "bvb", "bpb"}, 'b', Items.IRON_BLOCK, 'p', gl, 'v', Items.LAPIS_BLOCK)},
				{"wildcatter:coke_oven_battery", Bfs04Scenes.grid(new String[] {"bbb", "bfb", "bbb"}, 'b', Items.BRICKS, 'f', Items.BLAST_FURNACE)},
				{"wildcatter:ammonia_converter", Bfs04Scenes.grid(new String[] {"sps", "ifi", "sis"}, 's', st, 'p', gl, 'i', Items.IRON_BLOCK, 'f', Items.BLAST_FURNACE)},
				{"wildcatter:lpg_bullet", Bfs04Scenes.grid(new String[] {"iii", "ipi", "iii"}, 'i', Items.IRON_BLOCK, 'p', gl)},
				{"wildcatter:membrane_cell_room", Bfs04Scenes.grid(new String[] {"sps", "cic", "scs"}, 's', st, 'p', gl, 'c', "minecraft:copper_block", 'i', Items.IRON_BLOCK)},
				{"wildcatter:rectifier_mv", Bfs04Scenes.grid(new String[] {"scs", "crc", "sis"}, 's', st, 'c', "minecraft:copper_block", 'r', Items.REDSTONE_BLOCK, 'i', Items.IRON_BLOCK)},
				{"wildcatter:dc_bus_4k", Bfs04Scenes.grid(new String[] {"ccc", "b b", "   "}, 'c', Items.COPPER_INGOT, 'b', Items.BRICK)},
				{"wildcatter:dc_bus_16k", Bfs04Scenes.grid(new String[] {"ccc", "b b", "   "}, 'c', "minecraft:copper_block", 'b', Items.BRICK)},
				{"wildcatter:calcium_chloride_unit", Bfs04Scenes.grid(new String[] {"shs", "pcp", "sxs"}, 's', st, 'h', Items.HOPPER, 'p', gl, 'c', Items.CAULDRON, 'x', Items.PISTON)},
				{"wildcatter:bentonite_dryer", Bfs04Scenes.grid(new String[] {"shs", "bpb", "sxs"}, 's', st, 'h', Items.HOPPER, 'b', Items.BRICKS, 'p', gl, 'x', Items.BLAST_FURNACE)},
				{"wildcatter:frasch_wellhead", Bfs04Scenes.grid(new String[] {"ppp", "svs", " s "}, 'p', gl, 's', st, 'v', Items.LEVER)},
		};
		StringBuilder ok = new StringBuilder();
		for (Object[] c : cases) {
			var input = (net.minecraft.world.item.crafting.CraftingInput) c[1];
			var recipe = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, helper.getLevel());
			ItemStack out = recipe.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
			check(helper, out.is(BuiltInRegistries.ITEM.getValue(Identifier.parse((String) c[0]))), "the episode's grid for " + c[0] + " should craft it, not " + out);
			ok.append(c[0].toString().substring(11)).append(" x").append(out.getCount()).append(' ');
		}
		log("bfs08_recipes", "ok: " + ok);
		helper.succeed();
	}
}

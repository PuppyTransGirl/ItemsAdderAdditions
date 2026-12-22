package toutouchien.itemsadderadditions.feature.recipe.brewing;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import toutouchien.itemsadderadditions.common.namespace.NamespaceUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BrewingRecipeHandlerTest {
    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        NamespaceUtils.initVanillaCache();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void loadsInputAliasAndMatchesOnlySimilarBottleSlots() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                example:
                  input:
                    item: POTION
                  ingredient:
                    item: NETHER_WART
                  result:
                    item: GLASS_BOTTLE
                  brew_time: 300
                """);

        handler.load("testpack", yaml);

        BrewerInventory inventory = mock(BrewerInventory.class);
        when(inventory.getIngredient()).thenReturn(new ItemStack(Material.NETHER_WART));
        when(inventory.getItem(0)).thenReturn(potion(Material.POTION, PotionType.AWKWARD));
        when(inventory.getItem(1)).thenReturn(new ItemStack(Material.WATER_BUCKET));
        when(inventory.getItem(2)).thenReturn(potion(Material.POTION, PotionType.AWKWARD));

        BrewingRecipeMatch match = handler.match(inventory);

        assertNotNull(match);
        assertEquals(2, match.matchedSlots());
        assertEquals(300, match.recipe().brewTime());
        assertEquals(1, match.recipe().fuelCost());
    }

    @Test
    void skipsInvalidConsumeAmount() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                bad:
                  base:
                    item: POTION
                  ingredient:
                    item: NETHER_WART
                    consume: 0
                  result:
                    item: GLASS_BOTTLE
                """);

        handler.load("testpack", yaml);

        assertEquals(0, handler.loadedCount());
    }

    @Test
    void missingBaseAndInputDoesNotLoad() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                bad:
                  ingredient:
                    item: NETHER_WART
                  result:
                    item: GLASS_BOTTLE
                """);

        handler.load("testpack", yaml);

        assertEquals(0, handler.loadedCount());
    }

    @Test
    void matchRequiresEnoughIngredientAmount() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                example:
                  base:
                    item: POTION
                  ingredient:
                    item: NETHER_WART
                    consume: 2
                  result:
                    item: GLASS_BOTTLE
                """);
        handler.load("testpack", yaml);

        BrewerInventory inventory = mock(BrewerInventory.class);
        when(inventory.getIngredient()).thenReturn(new ItemStack(Material.NETHER_WART, 1));
        when(inventory.getItem(0)).thenReturn(potion(Material.POTION, PotionType.AWKWARD));

        assertNull(handler.match(inventory));
    }

    @Test
    void basePotionDefaultsToAwkwardWhenPotionTypeOmitted() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                example:
                  base:
                    item: POTION
                  ingredient:
                    item: BROWN_MUSHROOM
                  result:
                    item: STICK
                """);
        handler.load("testpack", yaml);

        assertEquals(1, handler.loadedCount());
        PotionMeta meta = (PotionMeta) handler.recipes().getFirst().base().getItemMeta();
        assertEquals(PotionType.AWKWARD, meta.getBasePotionType());

        BrewerInventory waterInventory = mock(BrewerInventory.class);
        when(waterInventory.getIngredient()).thenReturn(new ItemStack(Material.BROWN_MUSHROOM));
        when(waterInventory.getItem(0)).thenReturn(potion(Material.POTION, PotionType.WATER));
        assertNull(handler.match(waterInventory));

        BrewerInventory awkwardInventory = mock(BrewerInventory.class);
        when(awkwardInventory.getIngredient()).thenReturn(new ItemStack(Material.BROWN_MUSHROOM));
        when(awkwardInventory.getItem(0)).thenReturn(potion(Material.POTION, PotionType.AWKWARD));
        assertNotNull(handler.match(awkwardInventory));
    }

    @Test
    void baseSupportsExplicitPotionType() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                example:
                  base:
                    item: POTION
                    potion_type: water
                  ingredient:
                    item: BROWN_MUSHROOM
                  result:
                    item: STICK
                """);
        handler.load("testpack", yaml);

        assertEquals(1, handler.loadedCount());
        PotionMeta meta = (PotionMeta) handler.recipes().getFirst().base().getItemMeta();
        assertEquals(PotionType.WATER, meta.getBasePotionType());

        BrewerInventory waterInventory = mock(BrewerInventory.class);
        when(waterInventory.getIngredient()).thenReturn(new ItemStack(Material.BROWN_MUSHROOM));
        when(waterInventory.getItem(0)).thenReturn(potion(Material.POTION, PotionType.WATER));
        assertNotNull(handler.match(waterInventory));
    }

    @Test
    void invalidBasePotionTypeSkipsRecipe() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                bad:
                  base:
                    item: POTION
                    potion_type: nonexistent_potion
                  ingredient:
                    item: BROWN_MUSHROOM
                  result:
                    item: STICK
                """);
        handler.load("testpack", yaml);

        assertEquals(0, handler.loadedCount());
    }

    @Test
    void basePotionTypeOnNonPotionItemSkipsRecipe() {
        BrewingRecipeHandler handler = new BrewingRecipeHandler(new NoopBrewingMixRegistry());
        YamlConfiguration yaml = yaml("""
                bad:
                  base:
                    item: GLASS_BOTTLE
                    potion_type: awkward
                  ingredient:
                    item: BROWN_MUSHROOM
                  result:
                    item: STICK
                """);
        handler.load("testpack", yaml);

        assertEquals(0, handler.loadedCount());
    }

    private static ItemStack potion(Material material, PotionType type) {
        ItemStack stack = new ItemStack(material);
        PotionMeta meta = (PotionMeta) stack.getItemMeta();
        meta.setBasePotionType(type);
        stack.setItemMeta(meta);
        return stack;
    }

    private static YamlConfiguration yaml(String source) {
        YamlConfiguration cfg = new YamlConfiguration();
        try {
            cfg.loadFromString(source);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return cfg;
    }

    private static final class NoopBrewingMixRegistry implements BrewingRecipeHandler.BrewingMixRegistry {
        @Override
        public void add(io.papermc.paper.potion.PotionMix mix) {
        }

        @Override
        public void remove(org.bukkit.NamespacedKey key) {
        }
    }
}

package com.ssbleach.item;

import com.ssbleach.SsBleach;
import com.ssbleach.zanpakuto.ZanpakutoItem;
import com.ssbleach.hollow.ModEntities;
import com.ssbleach.hueco.ModBlocks;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SsBleach.ID);

    /** The body of the Zangetsu Memory. */
    public static final RegistryObject<Item> ZANGETSU = ITEMS.register("zangetsu",
            () -> new SwordItem(Tiers.NETHERITE, 7, -2.6f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    /** The bodies of Senbonzakura and Hyorinmaru: quicker and lighter than Zangetsu. */
    public static final RegistryObject<Item> SENBONZAKURA = ITEMS.register("senbonzakura", () -> new SwordItem(Tiers.NETHERITE, 5, -2.2f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> HYORINMARU = ITEMS.register("hyorinmaru", () -> new SwordItem(Tiers.NETHERITE, 6, -2.4f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    /** The bodies of Ryujin Jakka and Kyoka Suigetsu. */
    public static final RegistryObject<Item> RYUJIN_JAKKA = ITEMS.register("ryujin_jakka", () -> new SwordItem(Tiers.NETHERITE, 7, -2.5f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> KYOKA_SUIGETSU = ITEMS.register("kyoka_suigetsu", () -> new SwordItem(Tiers.NETHERITE, 6, -2.3f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    /** The body of the forest king's Memory: light, and the quickest of them all. */
    public static final RegistryObject<Item> SHIROTSUNO_BLADE = ITEMS.register("shirotsuno_blade", () -> new SwordItem(Tiers.NETHERITE, 6, -1.8f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    /** The body of the Memory Kazoe leaves: long, and it reaches further than it should. */
    public static final RegistryObject<Item> KAZOE_BLADE = ITEMS.register("kazoe_blade", () -> new SwordItem(Tiers.NETHERITE, 7, -2.3f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    /** The body of Meridian's bow. */
    public static final RegistryObject<Item> SLEEPLESS = ITEMS.register("sleepless", () -> new Sleepless(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** The body of the weight Omoshi leaves. */
    public static final RegistryObject<Item> DEADWEIGHT = ITEMS.register("deadweight", () -> new Deadweight(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** What's left by the one who ate them, and by the one who made them. */
    public static final RegistryObject<Item> GATHERED_FACES = ITEMS.register("gathered_faces", () -> new com.ssbleach.nine.Gathered(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> TENTH_PIECE = ITEMS.register("tenth_piece", () -> new com.ssbleach.nine.Tenth(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** The body of what Toi leaves: the last sword there is. */
    public static final RegistryObject<Item> KOTAE = ITEMS.register("kotae", () -> new SwordItem(Tiers.NETHERITE, 8, -2.2f, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    /** A player's own blade, shaped by the quiz. Never in a creative tab: a blank one belongs to nobody. */
    public static final RegistryObject<Item> ZANPAKUTO = ITEMS.register("zanpakuto",
            () -> new ZanpakutoItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> MASK_SHARD = material("mask_shard", Rarity.COMMON);
    public static final RegistryObject<Item> REISHI_DUST = material("reishi_dust", Rarity.COMMON);
    public static final RegistryObject<Item> MENOS_CLOTH = material("menos_cloth", Rarity.UNCOMMON);
    public static final RegistryObject<Item> INTACT_MASK = ITEMS.register("intact_mask", () -> new com.ssbleach.nine.WornMask(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HOURGLASS_STEEL = material("hourglass_steel", Rarity.RARE);
    public static final RegistryObject<Item> WATCH_SILVER = material("watch_silver", Rarity.RARE);
    public static final RegistryObject<Item> FETTER_IRON = material("fetter_iron", Rarity.RARE);
    public static final RegistryObject<Item> DAWN_THREAD = material("dawn_thread", Rarity.EPIC);
    public static final RegistryObject<Item> GRAIN_OF_ZERO = ITEMS.register("grain_of_zero", () -> new GrainOfZero(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> SOUL_CANDY = ITEMS.register("soul_candy", () -> new SoulCandy(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> ROBE = robes("shihakusho_robe", ArmorItem.Type.CHESTPLATE, false, Rarity.UNCOMMON);
    public static final RegistryObject<Item> HAKAMA = robes("shihakusho_hakama", ArmorItem.Type.LEGGINGS, false, Rarity.UNCOMMON);
    public static final RegistryObject<Item> SANDALS = robes("shihakusho_sandals", ArmorItem.Type.BOOTS, false, Rarity.UNCOMMON);
    public static final RegistryObject<Item> CAPTAINS_HAORI = robes("captains_haori", ArmorItem.Type.CHESTPLATE, true, Rarity.EPIC);

    public static final RegistryObject<Item> CLOAK_OF_THREADS = robes("cloak_of_threads", ArmorItem.Type.CHESTPLATE, true, Rarity.EPIC);
    public static final RegistryObject<Item> UNWRITTEN_NAME = ITEMS.register("unwritten_name", () -> new com.ssbleach.kin.UnwrittenName(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));
    /** Nine of the first make the second, and that makes more of whoever uses it. */
    public static final RegistryObject<Item> HOGYOKU_FRAGMENT = ITEMS.register("hogyoku_fragment", () -> new com.ssbleach.kin.Evolution.Fragment(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    public static final RegistryObject<Item> HOGYOKU = ITEMS.register("hogyoku", () -> new com.ssbleach.kin.Evolution.Stone(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> REMEMBERING_GLASS = ITEMS.register("remembering_glass", () -> new RememberingGlass(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> GARGANTA_KEY = ITEMS.register("garganta_key", () -> new GargantaKey(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> ASAUCHI = ITEMS.register("asauchi", () -> new Asauchi(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> PLUMB_LINE = ITEMS.register("plumb_line", () -> new PlumbLine(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> HELL_BUTTERFLY = ITEMS.register("hell_butterfly", () -> new HellButterfly(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SQUAD_BADGE = ITEMS.register("squad_badge", () -> new com.ssbleach.squad.Badge(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()));
    public static final RegistryObject<Item> SOUL_PHONE = ITEMS.register("soul_phone", () -> new SoulPhone(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** What's left of a hole in the sky, what brings the next one, and what keeps it shut. */
    public static final RegistryObject<Item> RIFT_SPLINTER = material("rift_splinter", Rarity.RARE);
    public static final RegistryObject<Item> HOLLOW_BAIT = ITEMS.register("hollow_bait", () -> new com.ssbleach.invasion.HollowBait(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SKY_PIN = ITEMS.register("sky_pin", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)) {
        @Override
        public void appendHoverText(ItemStack s, net.minecraft.world.level.Level level, List<Component> out, net.minecraft.world.item.TooltipFlag flag) {
            out.add(Component.translatable("item.ssbleach.sky_pin.desc").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });
    public static final RegistryObject<Item> LESSER_EGG = egg("lesser_hollow", ModEntities.LESSER_HOLLOW, 0x2B333C, 0xECE5D0);
    public static final RegistryObject<Item> WINGED_EGG = egg("winged_hollow", ModEntities.WINGED_HOLLOW, 0x3A2C48, 0x8C3044);
    public static final RegistryObject<Item> PROWLER_EGG = egg("prowler", ModEntities.PROWLER, 0x2B333C, 0xC9683A), CRUSHER_EGG = egg("crusher", ModEntities.CRUSHER, 0x1F3A2B, 0xECE5D0), COILER_EGG = egg("coiler", ModEntities.COILER, 0xB09A74, 0x5C3A1E), SKITTER_EGG = egg("skitter", ModEntities.SKITTER, 0x4A2A5C, 0xE66EFF), LORD_EGG = egg("vasto_lorde", ModEntities.VASTO_LORDE, 0xECEEF2, 0x4A3A96);
    public static final RegistryObject<Item> FISHER_EGG = egg("grand_fisher", ModEntities.GRAND_FISHER, 0x16343C, 0xAAF0FF);

    public static final RegistryObject<Item> MENOS_EGG = egg("menos_grande", ModEntities.MENOS_GRANDE, 0x1C1C26, 0xE6DDC4);
    public static final RegistryObject<Item> ADJUCHAS_EGG = egg("adjuchas", ModEntities.ADJUCHAS, 0x241F30, 0x7DFFB0);
    public static final RegistryObject<Item> KING_EGG = egg("shirotsuno", ModEntities.SHIROTSUNO, 0x4A4A56, 0xFF5A48);

    public static final RegistryObject<Item> COUNTSWORN_EGG = egg("countsworn", ModEntities.COUNTSWORN, 0x1B4048, 0xEDE4CF);
    public static final RegistryObject<Item> KAZOE_EGG = egg("kazoe", ModEntities.KAZOE, 0xEDE4CF, 0xE0A94A);

    public static final RegistryObject<Item> WAKEFUL_EGG = egg("wakeful", ModEntities.WAKEFUL, 0x262A5C, 0xFFB0C4);
    public static final RegistryObject<Item> TETHERED_EGG = egg("tethered", ModEntities.TETHERED, 0x4A413E, 0xFF9A3C);
    public static final RegistryObject<Item> OMOSHI_EGG = egg("omoshi", ModEntities.OMOSHI, 0x2A2628, 0x9A5A34);
    public static final RegistryObject<Item> HITOTSU_EGG = egg("hitotsu", ModEntities.HITOTSU, 0x1C1628, 0xE8E0D4), KUDAKI_EGG = egg("kudaki", ModEntities.KUDAKI, 0x1A2046, 0xB79CFF);
    public static final RegistryObject<Item> MURMUR_EGG = egg("murmur", ModEntities.MURMUR, 0xF2E8DA, 0xE0A94A);
    public static final RegistryObject<Item> TOI_EGG = egg("toi", ModEntities.TOI, 0xF6EEDC, 0x2C3F8E);
    public static final RegistryObject<Item> MERIDIAN_EGG = egg("meridian", ModEntities.MERIDIAN, 0xDCE2F4, 0x3A3F86);

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SsBleach.ID);
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ssbleach")).icon(() -> new ItemStack(ZANGETSU.get()))
            .displayItems((params, out) -> {
                List.of(ZANGETSU, SENBONZAKURA, HYORINMARU, RYUJIN_JAKKA, KYOKA_SUIGETSU, SHIROTSUNO_BLADE, KAZOE_BLADE, SLEEPLESS, DEADWEIGHT, GATHERED_FACES, TENTH_PIECE, KOTAE, ASAUCHI, HOGYOKU, HOGYOKU_FRAGMENT, GRAIN_OF_ZERO, HELL_BUTTERFLY, GARGANTA_KEY, PLUMB_LINE, SOUL_PHONE, SQUAD_BADGE, HOLLOW_BAIT, SKY_PIN, RIFT_SPLINTER, ROBE, HAKAMA, SANDALS, CAPTAINS_HAORI, CLOAK_OF_THREADS, REMEMBERING_GLASS, UNWRITTEN_NAME, SOUL_CANDY, MASK_SHARD, REISHI_DUST, MENOS_CLOTH, INTACT_MASK, HOURGLASS_STEEL, WATCH_SILVER, FETTER_IRON, DAWN_THREAD,
                            LESSER_EGG, WINGED_EGG, FISHER_EGG, MENOS_EGG, ADJUCHAS_EGG, KING_EGG, COUNTSWORN_EGG, KAZOE_EGG, WAKEFUL_EGG, MERIDIAN_EGG, TETHERED_EGG, OMOSHI_EGG, HITOTSU_EGG, KUDAKI_EGG, MURMUR_EGG, TOI_EGG)
                    .forEach(i -> out.accept(i.get()));
                ModBlocks.BLOCKS.getEntries().stream().filter(b -> b.get().asItem() != net.minecraft.world.item.Items.AIR).forEach(b -> out.accept(b.get())); // some are only ever part of a place, and nobody can hold one
            }).build());

    private static RegistryObject<Item> egg(String mob, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ITEMS.register(mob + "_spawn_egg", () -> new ForgeSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static RegistryObject<Item> material(String name, Rarity rarity) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().rarity(rarity)));
    }

    private static RegistryObject<Item> robes(String name, ArmorItem.Type type, boolean haori, Rarity rarity) {
        return ITEMS.register(name, () -> new Shihakusho(type, haori, new Item.Properties().rarity(rarity)));
    }

    private ModItems() {
    }
}

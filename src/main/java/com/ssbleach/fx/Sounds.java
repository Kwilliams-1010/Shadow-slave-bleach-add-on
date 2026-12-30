package com.ssbleach.fx;

import com.ssbleach.SsBleach;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Everything the add-on can be heard doing. The sounds themselves are made by tools/sfx.py and tools/music.py. */
public final class Sounds {
    private static final DeferredRegister<SoundEvent> ALL = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SsBleach.ID);
    public static final RegistryObject<SoundEvent> SLASH = of("slash", 24);
    public static final RegistryObject<SoundEvent> SLASH_HEAVY = of("slash_heavy", 36);
    public static final RegistryObject<SoundEvent> CUT = of("cut", 24);
    public static final RegistryObject<SoundEvent> FLASH_STEP = of("flash_step", 30);
    public static final RegistryObject<SoundEvent> CLASH = of("clash", 30);
    public static final RegistryObject<SoundEvent> DRAW_STEEL = of("draw_steel", 24);
    public static final RegistryObject<SoundEvent> SHIKAI = of("shikai", 48);
    public static final RegistryObject<SoundEvent> BANKAI = of("bankai", 96);
    public static final RegistryObject<SoundEvent> BANKAI_RISE = of("bankai_rise", 72);
    public static final RegistryObject<SoundEvent> ULTIMATE = of("ultimate", 120);
    public static final RegistryObject<SoundEvent> LAST_BLOW = of("last_blow", 144);
    public static final RegistryObject<SoundEvent> WAVE = of("wave", 48);
    public static final RegistryObject<SoundEvent> CERO_CHARGE = of("cero_charge", 60);
    public static final RegistryObject<SoundEvent> CERO = of("cero", 96);
    public static final RegistryObject<SoundEvent> HOLLOW_VOICE = of("hollow_voice", 30);
    public static final RegistryObject<SoundEvent> HOLLOW_HURT = of("hollow_hurt", 24);
    public static final RegistryObject<SoundEvent> HOLLOW_DEATH = of("hollow_death", 36);
    public static final RegistryObject<SoundEvent> HOLLOW_ROAR = of("hollow_roar", 72);
    public static final RegistryObject<SoundEvent> GIANT_VOICE = of("giant_voice", 72);
    public static final RegistryObject<SoundEvent> WINGED_VOICE = of("winged_voice", 42);
    public static final RegistryObject<SoundEvent> MASK_CRACK = of("mask_crack", 30);
    public static final RegistryObject<SoundEvent> MASK_ON = of("mask_on", 42);
    public static final RegistryObject<SoundEvent> MASK_ROT = of("mask_rot", 36);
    public static final RegistryObject<SoundEvent> TEAR = of("tear", 48);
    public static final RegistryObject<SoundEvent> BUTTERFLY = of("butterfly", 24);
    public static final RegistryObject<SoundEvent> FIRE = of("fire", 42);
    public static final RegistryObject<SoundEvent> ICE = of("ice", 42);
    public static final RegistryObject<SoundEvent> STORM = of("storm", 72);
    public static final RegistryObject<SoundEvent> GALE = of("gale", 42);
    public static final RegistryObject<SoundEvent> DUSK = of("dusk", 42);
    public static final RegistryObject<SoundEvent> MOONLIGHT = of("moonlight", 42);
    public static final RegistryObject<SoundEvent> BLOOD = of("blood", 36);
    public static final RegistryObject<SoundEvent> STONE = of("stone", 48);
    public static final RegistryObject<SoundEvent> BLAST = of("blast", 72);
    public static final RegistryObject<SoundEvent> HEARTBEAT = of("heartbeat", 36);
    public static final RegistryObject<SoundEvent> GONG = of("gong", 72);
    public static final RegistryObject<SoundEvent> CLOCK = of("clock", 24);
    public static final RegistryObject<SoundEvent> SQUAD_BELL = of("squad_bell", 48);
    public static final RegistryObject<SoundEvent> ALARM = of("alarm", 72);
    public static final RegistryObject<SoundEvent> PROMOTED = of("promoted", 24);
    public static final RegistryObject<SoundEvent> MISSION_DONE = of("mission_done", 24);
    public static final RegistryObject<SoundEvent> LEVEL_UP = of("level_up", 24);

    public static final RegistryObject<SoundEvent> CHANT = of("chant", 24);
    public static final RegistryObject<SoundEvent> SPELL_READY = of("spell_ready", 24);
    public static final RegistryObject<SoundEvent> SPELL_CAST = of("spell_cast", 48);
    public static final RegistryObject<SoundEvent> BIND = of("bind", 42);
    public static final RegistryObject<SoundEvent> WARD = of("ward", 42);
    public static final RegistryObject<SoundEvent> MEND = of("mend", 36);

    /** Ones that go round and round. */
    public static final java.util.Map<String, RegistryObject<SoundEvent>> MUSIC = java.util.Map.ofEntries(
            music("grand_fisher"),
            music("shirotsuno"),
            music("kazoe"),
            music("meridian"),
            music("omoshi"),
            music("toi"),
            music("hitotsu"),
            music("kudaki"),
            music("the_line"),
            music("within"),
            music("the_opening"),
            music("seireitei"),
            music("white_desert"));

    private Sounds() {
    }

    private static RegistryObject<SoundEvent> of(String id, float far) {
        return ALL.register(id, () -> SoundEvent.createFixedRangeEvent(SsBleach.id(id), far));
    }

    private static java.util.Map.Entry<String, RegistryObject<SoundEvent>> music(String id) {
        return java.util.Map.entry(id, ALL.register("music." + id, () -> SoundEvent.createVariableRangeEvent(SsBleach.id("music." + id))));
    }

    public static void register(IEventBus bus) {
        ALL.register(bus);
    }

    /** These already sound the size they are: whatever asks for higher or lower gets a little of it. */
    public static float near(float pitch) {
        return Math.max(0.6f, Math.min(1.6f, 1 + (pitch - 1) * 0.35f));
    }
}

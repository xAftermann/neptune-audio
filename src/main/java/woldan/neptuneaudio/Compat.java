/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
//? if >=1.19.3
import net.minecraft.core.registries.BuiltInRegistries;
//? else
//~ import net.minecraft.core.Registry;
//? end
import net.minecraft.client.Camera;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import java.util.function.Predicate;
import net.minecraft.world.level.Level;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.CampfireBlock;
//? if >=1.16
import net.minecraft.world.level.block.BaseFireBlock;
//? else
//~ import net.minecraft.world.level.block.FireBlock;
//? end
//? if <1.17
//~ import woldan.neptuneaudio.mixin.ParticleMixin;
//? end
import net.minecraft.world.level.chunk.LevelChunkSection;
//? if >=1.18.2
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
//? end
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
//? if >=1.17
import net.minecraft.world.level.material.FogType;
//? else
//~ import net.minecraft.tags.FluidTags;
//? end
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
//? if <1.16
//~ import net.minecraft.world.level.dimension.DimensionType;
//? end
//? if >=1.21.2
//~ import net.minecraft.server.level.ParticleStatus;
//? else
import net.minecraft.client.ParticleStatus;
//? end
//? if >=1.21.11
//~ import net.minecraft.resources.Identifier;
//? else
import net.minecraft.resources.ResourceLocation;
//? end
//? if >=1.21.9
//~ import net.minecraft.client.particle.SingleQuadParticle;
//? end
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
//? if >=1.16
import net.minecraft.network.chat.MutableComponent;
//? end
//? if <1.19
//~ import net.minecraft.network.chat.TextComponent;
//? end

/** Everything that is written differently from one version of the game to the next. */
public final class Compat {
    private Compat() {
    }

    /** The registry name of an item without its namespace, like "iron_sword". */
    public static String name(Item item) {
        //? if >=1.19.3
        return BuiltInRegistries.ITEM.getKey(item).getPath();
        //? else
        //~ return Registry.ITEM.getKey(item).getPath();
        //? end
    }

    /** The registry name of a block without its namespace, like "red_sand". */
    public static String name(BlockState state) {
        //? if >=1.19.3
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        //? else
        //~ return Registry.BLOCK.getKey(state.getBlock()).getPath();
        //? end
    }

    /** The registry name of the type of an entity without its namespace, like "trident". */
    public static String name(Entity entity) {
        //? if >=1.19.3
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
        //? else
        //~ return Registry.ENTITY_TYPE.getKey(entity.getType()).getPath();
        //? end
    }

    private static Camera camera() {
        //? if >=26.2
        //~ return Minecraft.getInstance().gameRenderer.mainCamera();
        //? else
        return Minecraft.getInstance().gameRenderer.getMainCamera();
        //? end
    }

    /** Where the player hears and sees from. */
    public static Vec3 eye() {
        //? if >=1.21.11
        //~ return camera().position();
        //? else
        return camera().getPosition();
        //? end
    }

    /** Boats, rafts and minecarts, which only share a class from 1.20.3 on. */
    public static boolean vehicle(Entity entity) {
        String name = name(entity);
        return name.contains("boat") || name.contains("raft") || name.contains("minecart");
    }

    /** The players of the world on screen, empty without one. */
    public static java.util.List<AbstractClientPlayer> players() {
        Minecraft game = Minecraft.getInstance();
        return game.level == null ? java.util.Collections.<AbstractClientPlayer>emptyList() : game.level.players();
    }

    /** The entities of the world on screen, empty without one. */
    public static Iterable<Entity> entities() {
        Minecraft game = Minecraft.getInstance();
        return game.level == null ? java.util.Collections.<Entity>emptyList() : game.level.entitiesForRendering();
    }

    public static double x(Entity entity) {
        //? if >=1.15
        return entity.getX();
        //? else
        //~ return entity.x;
        //? end
    }

    public static double y(Entity entity) {
        //? if >=1.15
        return entity.getY();
        //? else
        //~ return entity.y;
        //? end
    }

    public static double z(Entity entity) {
        //? if >=1.15
        return entity.getZ();
        //? else
        //~ return entity.z;
        //? end
    }

    public static double eyeY(Entity entity) {
        //? if >=1.15
        return entity.getEyeY();
        //? else
        //~ return entity.y + entity.getEyeHeight();
        //? end
    }

    public static boolean sneaking(Entity entity) {
        //? if >=1.15
        return entity.isShiftKeyDown();
        //? else
        //~ return entity.isSneaking();
        //? end
    }

    public static boolean onGround(Entity entity) {
        //? if >=1.20
        return entity.onGround();
        //? elif >=1.16
        //~ return entity.isOnGround();
        //? else
        //~ return entity.onGround;
        //? end
    }

    public static Level level(Entity entity) {
        //? if >=1.20
        return entity.level();
        //? else
        //~ return entity.level;
        //? end
    }

    public static boolean cameraReady() {
        return camera().isInitialized();
    }

    /** True when the camera is under water. */
    public static boolean eyeInWater() {
        Camera camera = camera();
        if (!camera.isInitialized()) {
            return false;
        }
        //? if >=26.4
        //~ return camera.getFogType() == FogType.WATER;
        //? elif >=1.17
        return camera.getFluidInCamera() == FogType.WATER;
        //? else
        //~ return camera.getFluidInCamera().is(FluidTags.WATER);
        //? end
    }

    public static void open(Screen screen) {
        //? if >=26.2
        //~ Minecraft.getInstance().setScreenAndShow(screen);
        //? else
        Minecraft.getInstance().setScreen(screen);
        //? end
    }

    public static String namespace(SoundInstance sound) {
        //? if >=1.21.11
        //~ return sound.getIdentifier().getNamespace();
        //? else
        return sound.getLocation().getNamespace();
        //? end
    }

    public static String path(SoundInstance sound) {
        //? if >=1.21.11
        //~ return sound.getIdentifier().getPath();
        //? else
        return sound.getLocation().getPath();
        //? end
    }

    /** The block a point is in. */
    public static BlockPos pos(double x, double y, double z) {
        //? if >=1.19.4
        return BlockPos.containing(x, y, z);
        //? else
        //~ return new BlockPos(x, y, z);
        //? end
    }

    public static BlockPos pos(Vec3 at) {
        return pos(at.x, at.y, at.z);
    }

    public static final int OVERWORLD = 0;
    public static final int NETHER = 1;
    public static final int END = 2;

    /** NETHER, END, or OVERWORLD for the Overworld and every world of other mods. */
    public static int dimension(Level level) {
        //? if >=1.16
        return level.dimension() == Level.NETHER ? NETHER : level.dimension() == Level.END ? END : OVERWORLD;
        //? else
        //~ DimensionType type = level.dimension.getType();
        //~ return type == DimensionType.NETHER ? NETHER : type == DimensionType.THE_END ? END : OVERWORLD;
        //? end
    }

    /** True from the first swing of the arm until it is back. */
    public static boolean swinging(LivingEntity entity) {
        //? if >=26.3
        //~ return entity.isSwinging();
        //? else
        return entity.swinging;
        //? end
    }

    /** True when the block at this spot stops whatever moves into it. */
    public static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** An id in the namespace of this mod. */
    //? if >=1.21.11
    //~ public static Identifier id(String path) {
    //~     return Identifier.fromNamespaceAndPath(NeptuneAudio.ID, path);
    //~ }
    //? elif >=1.21
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NeptuneAudio.ID, path);
    }
    //? else
    //~ public static ResourceLocation id(String path) {
    //~     return new ResourceLocation(NeptuneAudio.ID, path);
    //~ }
    //? end

    /** The id of a sound event. */
    //? if >=1.21.11
    //~ public static Identifier id(SoundEvent event) {
    //~     return event.location();
    //~ }
    //? elif >=1.21.2
    //~ public static ResourceLocation id(SoundEvent event) {
    //~     return event.location();
    //~ }
    //? else
    public static ResourceLocation id(SoundEvent event) {
        return event.getLocation();
    }
    //? end

    /** How much of the own particles the particle option of the player lets through. */
    public static float particles() {
        //? if >=1.19
        ParticleStatus status = Minecraft.getInstance().options.particles().get();
        //? else
        //~ ParticleStatus status = Minecraft.getInstance().options.particles;
        //? end
        return status == ParticleStatus.ALL ? 1.0F : status == ParticleStatus.DECREASED ? 0.45F : 0.12F;
    }

    public static void color(Particle particle, float red, float green, float blue) {
        //? if >=1.21.9
        //~ if (particle instanceof SingleQuadParticle) {
        //~     ((SingleQuadParticle) particle).setColor(red, green, blue);
        //~ }
        //? else
        particle.setColor(red, green, blue);
        //? end
    }

    /** How far the nether portal effect has come over the screen, now or one tick before. */
    public static float portal(LocalPlayer player, boolean before) {
        //? if >=1.21.5
        //~ return before ? player.oPortalEffectIntensity : player.portalEffectIntensity;
        //? elif >=1.20
        return before ? player.oSpinningEffectIntensity : player.spinningEffectIntensity;
        //? else
        //~ return before ? player.oPortalTime : player.portalTime;
        //? end
    }

    /** 0 when nothing falls at this spot, 1 for rain and 2 for snow. */
    public static int weather(Level level, BlockPos pos) {
        //? if >=1.21.2
        //~ Biome.Precipitation fall = level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel());
        //? elif >=1.19.4
        Biome.Precipitation fall = level.getBiome(pos).value().getPrecipitationAt(pos);
        //? end
        //? if >=1.19.4
        return fall == Biome.Precipitation.RAIN ? 1 : fall == Biome.Precipitation.SNOW ? 2 : 0;
        //? else
        //? if >=1.18.2
        //~ Biome biome = level.getBiome(pos).value();
        //~ boolean cold = biome.coldEnoughToSnow(pos);
        //? elif >=1.18
        //~ Biome biome = level.getBiome(pos);
        //~ boolean cold = biome.coldEnoughToSnow(pos);
        //? elif >=1.17
        //~ Biome biome = level.getBiome(pos);
        //~ boolean cold = biome.isColdEnoughToSnow(pos);
        //? else
        //~ Biome biome = level.getBiome(pos);
        //~ boolean cold = biome.getTemperature(pos) < 0.15F;
        //? end
        //~ if (biome.getPrecipitation() == Biome.Precipitation.NONE) {
        //~     return 0;
        //~ }
        //~ return cold ? 2 : 1;
        //? end
    }

    /** How open a stretch of water at this spot sounds: 1 for sea and beach, 0.4 for a river, 0.6 for the rest. */
    public static float shore(Level level, BlockPos pos) {
        //? if >=1.18.2
        Holder<Biome> biome = level.getBiome(pos);
        boolean coast = biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_BEACH);
        return coast ? 1.0F : biome.is(BiomeTags.IS_RIVER) ? 0.4F : 0.6F;
        //? else
        //~ Biome.BiomeCategory kind = level.getBiome(pos).getBiomeCategory();
        //~ boolean coast = kind == Biome.BiomeCategory.OCEAN || kind == Biome.BiomeCategory.BEACH;
        //~ return coast ? 1.0F : kind == Biome.BiomeCategory.RIVER ? 0.4F : 0.6F;
        //? end
    }

    /** The section of blocks at these section coordinates, null when it is not loaded. */
    public static LevelChunkSection section(Level level, int x, int y, int z) {
        if (!level.hasChunk(x, z)) {
            return null;
        }
        //? if >=1.17
        int index = level.getSectionIndexFromSectionY(y);
        int count = level.getSectionsCount();
        //? else
        //~ int index = y;
        //~ int count = 16;
        //? end
        if (index < 0 || index >= count) {
            return null;
        }
        //? if >=1.18
        return level.getChunk(x, z).getSection(index);
        //? else
        //~ return level.getChunk(x, z).getSections()[index];
        //? end
    }

    /** False when the section surely holds none of the wanted blocks. */
    public static boolean mayHave(LevelChunkSection section, Predicate<BlockState> wanted) {
        //? if >=1.18
        return section != null && !section.hasOnlyAir() && section.maybeHas(wanted);
        //? elif >=1.16
        //~ return section != null && !section.isEmpty() && section.maybeHas(wanted);
        //? else
        //~ return section != null && !section.isEmpty();
        //? end
    }

    public static final int NONE = 0;
    public static final int AXE = 1;
    public static final int SHOVEL = 2;
    public static final int PICKAXE = 3;

    /** Ground that is dug with a shovel, for versions without the mining tags. */
    private static final java.util.Set<String> DUG = new java.util.HashSet<>(java.util.Arrays.asList("sand", "red_sand",
            "gravel", "dirt", "coarse_dirt", "grass_block", "podzol", "mycelium", "clay", "snow", "snow_block",
            "soul_sand", "soul_soil", "farmland", "grass_path"));

    /** The tool a block is best broken with, NONE when no tool matters. */
    public static int tool(BlockState state) {
        //? if >=1.17
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            return AXE;
        }
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return SHOVEL;
        }
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? PICKAXE : NONE;
        //? else
        //~ String name = name(state);
        //~ if (DUG.contains(name) || name.endsWith("concrete_powder")) {
        //~     return SHOVEL;
        //~ }
        //~ if (name.endsWith("_log") || name.endsWith("_wood") || name.endsWith("_planks") || name.endsWith("_stem")
        //~         || name.endsWith("_hyphae") || name.endsWith("_fence") || name.endsWith("_fence_gate")
        //~         || name.equals("chest") || name.equals("bookshelf") || name.equals("crafting_table")) {
        //~     return AXE;
        //~ }
        //~ return name.contains("stone") || name.endsWith("_ore") || name.contains("brick") ? PICKAXE : NONE;
        //? end
    }

    /** Open fire or a lit campfire. */
    public static boolean burning(BlockState state) {
        //? if >=1.16
        if (state.getBlock() instanceof BaseFireBlock) {
            return true;
        }
        //? else
        //~ if (state.getBlock() instanceof FireBlock) {
        //~     return true;
        //~ }
        //? end
        return state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT);
    }

    /** True when the block drops nothing without the right tool. */
    public static boolean needsTool(BlockState state) {
        //? if >=1.16
        return state.requiresCorrectToolForDrops();
        //? else
        //~ return !state.getMaterial().isAlwaysDestroyable();
        //? end
    }

    /** Fully frozen in powder snow, which only exists from 1.17 on. */
    public static boolean frozen(Entity entity) {
        //? if >=1.17
        return entity.isFullyFrozen();
        //? else
        //~ return false;
        //? end
    }

    public static void speed(Particle particle, double x, double y, double z) {
        //? if >=1.17
        particle.setParticleSpeed(x, y, z);
        //? else
        //~ ParticleMixin access = (ParticleMixin) particle;
        //~ access.neptune$xd(x);
        //~ access.neptune$yd(y);
        //~ access.neptune$zd(z);
        //? end
    }

    private static ClickEvent opens(String link) {
        //? if >=1.21.5
        //~ return new ClickEvent.OpenUrl(java.net.URI.create(link));
        //? else
        return new ClickEvent(ClickEvent.Action.OPEN_URL, link);
        //? end
    }

    /** Puts one line into the own chat, the name of every update is a link. */
    static void tellUpdates(LocalPlayer player, String start, java.util.List<NeptuneUpdateChecker.Update> updates) {
        //? if >=1.19
        MutableComponent line = Component.literal(start + " ").withStyle(ChatFormatting.DARK_AQUA);
        //? elif >=1.16
        //~ MutableComponent line = new TextComponent(start + " ").withStyle(ChatFormatting.DARK_AQUA);
        //? else
        //~ Component line = new TextComponent(start + " ").withStyle(ChatFormatting.DARK_AQUA);
        //? end
        boolean first = true;
        for (NeptuneUpdateChecker.Update update : updates) {
            if (!first) {
                line.append(title(", "));
            }
            first = false;
            String text = update.name + " " + update.version;
            //? if >=1.19
            line.append(Component.literal(text).withStyle(s -> s.withClickEvent(opens(update.link))
                    .withColor(ChatFormatting.AQUA).withUnderlined(true)));
            //? elif >=1.16
            //~ line.append(new TextComponent(text).withStyle(s -> s.withClickEvent(opens(update.link))
            //~         .withColor(ChatFormatting.AQUA).withUnderlined(true)));
            //? else
            //~ line.append(new TextComponent(text).withStyle(s -> s.setClickEvent(opens(update.link))
            //~         .setColor(ChatFormatting.AQUA).setUnderlined(true)));
            //? end
        }
        //? if >=26.1
        //~ player.sendSystemMessage(line);
        //? else
        player.displayClientMessage(line, false);
        //? end
    }

    /** A plain text for a title. */
    public static Component title(String text) {
        //? if >=1.19
        return Component.literal(text);
        //? else
        //~ return new TextComponent(text);
        //? end
    }

    /** A plain text for a widget, before 1.16 widgets took a String. */
    //? if >=1.16
    public static Component text(String text) {
        return title(text);
    }
    //? else
    //~ public static String text(String text) {
    //~     return text;
    //~ }
    //? end

    public static Button button(int x, int y, int wide, int high, String label, Button.OnPress press) {
        //? if >=1.19.3
        return Button.builder(text(label), press).bounds(x, y, wide, high).build();
        //? else
        //~ return new Button(x, y, wide, high, text(label), press);
        //? end
    }

    public static void label(Button button, String label) {
        button.setMessage(text(label));
    }
}

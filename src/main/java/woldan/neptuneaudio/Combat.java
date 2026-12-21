/*
 * Neptune Shader
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 */
package woldan.neptuneaudio;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The sounds of a fight that the game leaves out, and the wind of a glide. Everything is read from what is on screen. */
final class Combat {
    private static final SoundEvent SWING = Sounds.event("combat.swing");
    private static final SoundEvent BOW = Sounds.event("combat.bow");
    private static final SoundEvent CHAIN = Sounds.event("combat.chain");
    private static final SoundEvent PLATE = Sounds.event("combat.plate");
    private static final SoundEvent WHIZ = Sounds.event("combat.whiz");
    private static final Loop WIND = new Loop("elytra.wind", SoundSource.PLAYERS, false, true, 0.15F);
    private static final double REACH = 24.0;
    private static final double STRIDE = 1.7;

    /** What was last seen of one fighter. */
    private static final class Seen {
        private boolean swinging;
        private boolean drawing;
        private double walked;
        private double lastX;
        private double lastZ;
        private int age;
    }

    /** One arrow on its way, how near it came and whether it already sang. */
    private static final class Flight {
        private double nearest = Double.MAX_VALUE;
        private double last;
        private boolean own;
        private boolean sang;
        private int age;
    }

    private static final Map<Integer, Seen> FIGHTERS = new HashMap<>();
    private static final Map<Integer, Flight> ARROWS = new HashMap<>();
    private static double fallSpeed;
    private static int round;

    private Combat() {
    }

    static void clear() {
        FIGHTERS.clear();
        ARROWS.clear();
    }

    static void tick(Minecraft game) {
        LocalPlayer player = game.player;
        if (player == null || game.level == null) {
            WIND.aim(0.0F);
            return;
        }
        elytra(player);
        landing(player);
        if (game.isPaused()) {
            return;
        }
        round++;
        Vec3 eye = Compat.eye();
        boolean combat = Config.Toggle.COMBAT.on();
        for (Entity entity : Compat.entities()) {
            double x = Compat.x(entity);
            double y = Compat.y(entity);
            double z = Compat.z(entity);
            if (eye.distanceToSqr(x, y, z) > REACH * REACH || !combat) {
                continue;
            }
            if (entity instanceof LivingEntity) {
                fighter((LivingEntity) entity, x, y, z);
            } else if (Compat.name(entity).contains("arrow") || "trident".equals(Compat.name(entity))) {
                arrow(entity, eye, x, y, z);
            }
        }
        forget(FIGHTERS.values().iterator());
        for (Iterator<Flight> it = ARROWS.values().iterator(); it.hasNext();) {
            if (it.next().age != round) {
                it.remove();
            }
        }
    }

    private static void forget(Iterator<Seen> it) {
        while (it.hasNext()) {
            if (it.next().age != round) {
                it.remove();
            }
        }
    }

    private static void fighter(LivingEntity entity, double x, double y, double z) {
        Seen seen = FIGHTERS.get(entity.getId());
        if (seen == null) {
            seen = new Seen();
            seen.lastX = x;
            seen.lastZ = z;
            seen.swinging = Compat.swinging(entity);
            seen.drawing = entity.isUsingItem();
            FIGHTERS.put(entity.getId(), seen);
        }
        seen.age = round;
        float loud = Config.Dial.COMBAT.get();
        boolean swinging = Compat.swinging(entity);
        if (swinging && !seen.swinging && blade(entity.getMainHandItem())) {
            Sounds.at(SWING, SoundSource.PLAYERS, 0.45F * loud, 1.0F, x, y + 1.2, z, 0);
        }
        seen.swinging = swinging;
        boolean drawing = entity.isUsingItem();
        if (drawing && !seen.drawing && "bow".equals(Compat.name(entity.getUseItem().getItem()))) {
            Sounds.at(BOW, SoundSource.PLAYERS, 0.5F * loud, 1.0F, x, y + 1.2, z, 0);
        }
        seen.drawing = drawing;

        // Rings and plates knock at every second step of a run
        double dx = x - seen.lastX;
        double dz = z - seen.lastZ;
        seen.lastX = x;
        seen.lastZ = z;
        if (!entity.isSprinting() || !Compat.onGround(entity)) {
            seen.walked = 0.0;
            return;
        }
        seen.walked += Math.min(Math.sqrt(dx * dx + dz * dz), 1.0);
        if (seen.walked < STRIDE) {
            return;
        }
        seen.walked -= STRIDE;
        String chest = Compat.name(entity.getItemBySlot(EquipmentSlot.CHEST).getItem());
        String legs = Compat.name(entity.getItemBySlot(EquipmentSlot.LEGS).getItem());
        SoundEvent clink = chest.startsWith("chainmail") || legs.startsWith("chainmail") ? CHAIN
                : metal(chest) || metal(legs) ? PLATE : null;
        if (clink != null) {
            Sounds.at(clink, SoundSource.PLAYERS, 0.28F * loud, 1.0F, x, y + 0.9, z, 0);
        }
    }

    private static boolean blade(ItemStack stack) {
        String name = Compat.name(stack.getItem());
        return name.endsWith("_sword") || name.endsWith("_axe") || name.equals("trident") || name.equals("mace")
                || name.endsWith("_spear");
    }

    private static boolean metal(String armor) {
        return armor.startsWith("iron_") || armor.startsWith("golden_") || armor.startsWith("diamond_")
                || armor.startsWith("netherite_") || armor.startsWith("copper_");
    }

    // An arrow that passes close sings once, at the moment it is nearest
    private static void arrow(Entity entity, Vec3 eye, double x, double y, double z) {
        double distance = Math.sqrt(eye.distanceToSqr(x, y, z));
        Flight flight = ARROWS.get(entity.getId());
        if (flight == null) {
            flight = new Flight();
            // Shot by the player, or already lying around
            flight.own = distance < 4.0;
            flight.last = distance;
            ARROWS.put(entity.getId(), flight);
        }
        flight.age = round;
        double speed = entity.getDeltaMovement().length();
        if (!flight.own && !flight.sang && speed > 0.5 && flight.nearest < 3.5 && distance > flight.last) {
            flight.sang = true;
            float pitch = (float) Num.clamp(0.8 + speed * 0.12, 0.8, 1.3);
            Sounds.at(WHIZ, SoundSource.NEUTRAL, (float) (0.7 * (1.0 - flight.nearest / 4.0)) * Config.Dial.COMBAT.get(),
                    pitch, x, y, z, 0);
        }
        flight.nearest = Math.min(flight.nearest, distance);
        flight.last = distance;
    }

    // The wind grows and rises with the speed of the glide
    private static void elytra(LocalPlayer player) {
        if (!Config.Toggle.ELYTRA.on() || !player.isFallFlying()) {
            WIND.aim(0.0F);
            return;
        }
        float speed = (float) player.getDeltaMovement().length();
        float fast = Num.clamp((speed - 0.3F) / 2.0F, 0.0F, 1.0F);
        WIND.aim(0.75F * fast * Config.Dial.COMBAT.get(), 0.7F + 0.6F * fast);
    }

    // A hard landing jolts the view, one block more than a safe fall is already felt
    private static void landing(LocalPlayer player) {
        double down = -player.getDeltaMovement().y;
        if (Compat.onGround(player) && fallSpeed > 0.75 && !player.isFallFlying() && !player.isInWater()) {
            Shake.add(Num.clamp((float) (fallSpeed - 0.6) * 0.9F, 0.0F, 0.8F), 0);
        }
        fallSpeed = Compat.onGround(player) ? 0.0 : down;
    }
}

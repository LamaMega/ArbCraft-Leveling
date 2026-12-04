package net.attarax.arbcraft.AttributeModifiers;


import net.attarax.arbcraft.ArbCraftConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class StepHeightLevelHandler {

    // ResourceLocation for the attack speed modifier - replace "yourmodid" with your actual mod ID
    private static final ResourceLocation STEP_HEIGHT_BONUS_ID = ResourceLocation.fromNamespaceAndPath("arbcraft", "level_step_height_bonus");

    /** Saved on the player: false = the player turned the step height bonus off with the command. */
    private static final String ENABLED_KEY = "arbcraft_step_height_enabled";

    /** Saved on the player: true once they have been told they reached the required level. */
    private static final String NOTIFIED_KEY = "arbcraft_step_height_notified";

    /** The bonus is on by default; a player only has an entry once they have used the command. */
    public static boolean isEnabled(Player player) {
        CompoundTag data = player.getPersistentData();
        return !data.contains(ENABLED_KEY) || data.getBoolean(ENABLED_KEY);
    }

    /** Saves the player's choice and applies it right away instead of waiting for the next update. */
    public static void setEnabled(Player player, boolean enabled) {
        player.getPersistentData().putBoolean(ENABLED_KEY, enabled);
        updateStepHeightBonus(player);
    }

    /** Keeps the player's choice when they die and respawn. */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(ENABLED_KEY)) {
            event.getEntity().getPersistentData().putBoolean(ENABLED_KEY, old.getBoolean(ENABLED_KEY));
        }
        if (old.getBoolean(NOTIFIED_KEY)) {
            event.getEntity().getPersistentData().putBoolean(NOTIFIED_KEY, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();

        // Only run on server side and every 20 ticks (1 second)
        if (player.level().isClientSide || player.tickCount % ArbCraftConfig.ATTR_UPDATE_INTERVAL.get() != 0) {
            return;
        }

        updateStepHeightBonus(player);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        updateStepHeightBonus(event.getEntity());
    }

    public static void updateStepHeightBonus(Player player) {
        int playerLevel = player.experienceLevel;

        notifyIfUnlocked(player, playerLevel);

        // Remove existing modifier if present
        if (player.getAttribute(Attributes.STEP_HEIGHT).getModifier(STEP_HEIGHT_BONUS_ID) != null) {
            player.getAttribute(Attributes.STEP_HEIGHT).removeModifier(STEP_HEIGHT_BONUS_ID);
        }

        // Calculate Health bonus (adjust formula as needed)
        double stepHeightBonus = isEnabled(player) ? calculateStepHeightBonus(playerLevel) : 0;

        if (stepHeightBonus > 0) {
            // Create and apply the modifier
            AttributeModifier modifier = new AttributeModifier(
                    STEP_HEIGHT_BONUS_ID,
                    stepHeightBonus,
                    AttributeModifier.Operation.ADD_VALUE
            );

            player.getAttribute(Attributes.STEP_HEIGHT).addPermanentModifier(modifier);
        }
    }

    /** One time message the first time a player reaches the required level. */
    private static void notifyIfUnlocked(Player player, int playerLevel) {
        int requiredLevel = ArbCraftConfig.STEP_HEIGHT_REQUIRED_LEVEL.get();
        CompoundTag data = player.getPersistentData();
        if (playerLevel < requiredLevel || data.getBoolean(NOTIFIED_KEY)) {
            return;
        }
        data.putBoolean(NOTIFIED_KEY, true);
        player.sendSystemMessage(Component.literal(
                "§aYou reached level " + requiredLevel + " and unlocked §eStep Height§a! "
                        + "Use §e/arbcraft_stepHeight_enable true§a or §e/arbcraft_stepHeight_enable false§a "
                        + "to turn it on or off."));
    }

    private static double calculateStepHeightBonus(int level) {
        // Example formulas - adjust these to your preference:

        if (level >= ArbCraftConfig.STEP_HEIGHT_REQUIRED_LEVEL.get())
        {
            return ArbCraftConfig.STEP_HEIGHT_BONUS.get();
        }
        else{
            return 0;
        }
//        if (level > 4000){
//            return 3;  //Math.min(level * 0.002, 1);
//        }else {
//            return 0;
//        }
        // Linear scaling: 0.1 attack speed per level
//        return Math.min(level * 0.1, 0.3); //level * 0.001;

        // Logarithmic scaling (slower growth at higher levels):
        // return Math.log(level + 1) * 0.5;

        // Tiered scaling:
        // if (level >= 50) return 10.0;
        // if (level >= 30) return 5.0;
        // if (level >= 10) return 2.0;
        // return level * 0.2;

        // Capped linear scaling:
        // return Math.min(level * 0.15, 10.0); // Max 10 attack speed bonus
    }
}
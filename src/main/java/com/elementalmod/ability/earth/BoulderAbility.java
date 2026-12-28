package com.elementalmod.ability.earth;
import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.BoulderEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stamps a piece out of the ground and punches it away. Held, it grows into a boulder that rolls.
 *
 * <p>Beats in ticks: 0 the foot comes down, 5 the piece hangs in the air, 7 a tapped one is punched. Later
 * it leaves 2 ticks after the key was let go.
 */
public class BoulderAbility extends ChargedAbility {
	public BoulderAbility(ResourceLocation id) {
		super(id, 5, 40, 12, 26);
	}

	@Override
	public Element element() {
		return Element.EARTH;
	}

	@Override
	public boolean growsInHand() {
		return false;
	}

	@Override
	public boolean begin(ServerPlayer player) {
		BlockState ground = Ground.under(player);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground");
		}
		player.level().addFreshEntity(new BoulderEntity(player, ground));
		BendingMotion.BOULDER.play(player);
		Ground.spray((ServerLevel) player.level(), ground, player.position().add(player.getForward().multiply(1.3, 0.0, 1.3)), 14, 0.35, 0.3, 0.12);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.BOULDER_RISE, SoundSource.PLAYERS, 0.8f, 1.0f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		BoulderEntity boulder = BoulderEntity.beside(player);
		if (boulder != null && boulder.isHeld()) {
			boulder.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		BoulderEntity boulder = BoulderEntity.beside(player);
		if (boulder != null && boulder.isHeld()) {
			boulder.grow(charge);
			boulder.letGo();
		}
	}
}

package com.elementalmod.ability.earth;
import com.elementalmod.ability.ChargedAbility;
import com.elementalmod.ability.Element;
import com.elementalmod.ability.Targeting;
import com.elementalmod.bending.BendingMotion;
import com.elementalmod.bending.Ground;
import com.elementalmod.entity.TitanHandEntity;
import com.elementalmod.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Calls the hand of a giant out of the ground. It grows while the key is held, and strikes where the player
 * looks when the key is let go.
 *
 * <p>Beats in ticks: 0 the fingers break through, 14 it stands. After the key was let go it draws back, and
 * 9 ticks later it lands.
 */
public class TitanHandAbility extends ChargedAbility {
	private static final double NEAREST = 4.5;
	private static final double FARTHEST = 12.0;

	public TitanHandAbility(ResourceLocation id) {
		super(id, 50, 100, 360, 44);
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
		// Between the player and the place they look at, so that it can reach out to it.
		Vec3 way = Ground.lookedAt(player, 24.0).subtract(player.position());
		Vec3 ahead = Vec3.directionFromRotation(0.0f, player.getYRot());
		double far = Mth.clamp(way.horizontalDistance() - 4.0, NEAREST, FARTHEST);
		Vec3 place = Ground.surface(player, player.position().add(ahead.scale(far)).add(0.0, Mth.clamp(way.y, -4.0, 4.0), 0.0), 4.0, 8.0);
		BlockState ground = Ground.under(player.level(), place);
		if (ground == null) {
			return Targeting.refuse(player, "no_ground_there");
		}
		player.level().addFreshEntity(new TitanHandEntity(player, place, ground));
		BendingMotion.TITAN_HAND.play(player);
		player.level().playSound(null, place.x, place.y, place.z, ModSounds.TITAN_RISE, SoundSource.PLAYERS, 1.4f, 0.8f);
		return true;
	}

	@Override
	public void whileHeld(ServerPlayer player, float charge) {
		TitanHandEntity hand = TitanHandEntity.of(player);
		if (hand != null) {
			hand.grow(charge);
		}
	}

	@Override
	public void release(ServerPlayer player, float charge) {
		TitanHandEntity hand = TitanHandEntity.of(player);
		if (hand != null) {
			hand.grow(charge);
			hand.letGo();
		}
	}
}

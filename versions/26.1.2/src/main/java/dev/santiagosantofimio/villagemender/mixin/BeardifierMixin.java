package dev.santiagosantofimio.villagemender.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.santiagosantofimio.villagemender.GroundShaped;
import dev.santiagosantofimio.villagemender.VillageGround;
import java.util.List;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Beardifier.class)
public abstract class BeardifierMixin implements GroundShaped {
	@Shadow
	@Final
	private List<Beardifier.Rigid> pieces;
	@Shadow
	@Final
	private List<JigsawJunction> junctions;
	@Shadow
	@Final
	private BoundingBox affectedBox;
	@Unique
	private VillageGround villagemender$ground;

	@ModifyReturnValue(method = "forStructuresInChunk", at = @At("RETURN"))
	private static Beardifier villagemender$shapeVillageGround(Beardifier original, StructureManager structures, ChunkPos chunk) {
		VillageGround ground = VillageGround.forShaping(structures, chunk);
		return ground == null ? original : ((GroundShaped) original).villagemender$withGround(ground);
	}

	@ModifyReturnValue(method = "compute", at = @At("RETURN"))
	private double villagemender$addVillageGround(double original, DensityFunction.FunctionContext context) {
		return villagemender$ground == null ? original : original + villagemender$ground.density(context.blockX(), context.blockY(), context.blockZ());
	}

	@Override
	public Beardifier villagemender$withGround(VillageGround ground) {
		BoundingBox box = affectedBox == null ? ground.bounds() : BoundingBox.encapsulating(affectedBox, ground.bounds());
		Beardifier shaped = new Beardifier(pieces, junctions, box);
		((GroundShaped) shaped).villagemender$setGround(ground);
		return shaped;
	}

	@Override
	public void villagemender$setGround(VillageGround ground) {
		villagemender$ground = ground;
	}
}

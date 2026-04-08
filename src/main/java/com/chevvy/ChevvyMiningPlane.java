package com.chevvy;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

final class ChevvyMiningPlane {
	private static final ThreadLocal<Boolean> IN_CHAIN = ThreadLocal.withInitial(() -> false);

	private ChevvyMiningPlane() {}

	static boolean inChainedBreak() {
		return IN_CHAIN.get();
	}

	static void setChainedBreak(boolean value) {
		IN_CHAIN.set(value);
	}

	static List<BlockPos> offsetsForPlane(BlockPos center, Vec3d look) {
		double ax = Math.abs(look.x);
		double ay = Math.abs(look.y);
		double az = Math.abs(look.z);
		List<BlockPos> out = new ArrayList<>(9);
		if (ax >= ay && ax >= az) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -1; dz <= 1; dz++) {
					out.add(center.add(0, dy, dz));
				}
			}
		} else if (ay >= ax && ay >= az) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					out.add(center.add(dx, 0, dz));
				}
			}
		} else {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					out.add(center.add(dx, dy, 0));
				}
			}
		}
		return out;
	}
}

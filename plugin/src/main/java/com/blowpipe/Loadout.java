package com.blowpipe;

import lombok.Value;

/** What's in a blowpipe: the dart type and how many. */
@Value
class Loadout
{
	static final Loadout EMPTY = new Loadout(DartType.NONE, 0f);

	/** Never null; {@link DartType#NONE} when empty. */
	DartType type;

	/**
	 * Darts left, or null if the type is known but the count isn't. Fractional because darts used
	 * while firing are estimated from the ammo-saving chance.
	 */
	Float count;
}

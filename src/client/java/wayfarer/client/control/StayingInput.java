package wayfarer.client.control;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

/** The keyboard, and as well a key that keeps the player where they are while the AI thinks: jump at the surface of water or lava, or sneak on a ladder and where the floor burns. */
final class StayingInput extends ClientInput {
	private final ClientInput keyboard;
	private final boolean holdsOn;

	private StayingInput(ClientInput keyboard, boolean holdsOn) {
		this.keyboard = keyboard;
		this.holdsOn = holdsOn;
	}

	/** With jump, whatever is already pressed for them. */
	static ClientInput afloat(ClientInput input) {
		return with(input, false);
	}

	/** With sneak in the same way. */
	static ClientInput holdingOn(ClientInput input) {
		return with(input, true);
	}

	private static ClientInput with(ClientInput input, boolean holdsOn) {
		return input instanceof StayingInput staying && staying.holdsOn == holdsOn ? input : new StayingInput(keyboard(input), holdsOn);
	}

	/** The keyboard alone. */
	static ClientInput keyboard(ClientInput input) {
		return input instanceof StayingInput staying ? staying.keyboard : input;
	}

	@Override
	public void tick() {
		keyboard.tick();
		Input keys = keyboard.keyPresses;
		keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump() || !holdsOn, keys.shift() || holdsOn, keys.sprint());
		moveVector = keyboard.getMoveVector();
	}
}

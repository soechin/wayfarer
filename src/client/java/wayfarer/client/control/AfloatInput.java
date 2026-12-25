package wayfarer.client.control;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

/** The keyboard, and jump as well: keeps the player at the surface of water or lava while the AI thinks. */
final class AfloatInput extends ClientInput {
	private final ClientInput keyboard;

	private AfloatInput(ClientInput keyboard) {
		this.keyboard = keyboard;
	}

	/** With jump, whether it is already pressed for them or not. */
	static ClientInput with(ClientInput input) {
		return input instanceof AfloatInput ? input : new AfloatInput(input);
	}

	/** The keyboard alone. */
	static ClientInput without(ClientInput input) {
		return input instanceof AfloatInput afloat ? afloat.keyboard : input;
	}

	@Override
	public void tick() {
		keyboard.tick();
		Input keys = keyboard.keyPresses;
		keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), true, keys.shift(), keys.sprint());
		moveVector = keyboard.getMoveVector();
	}
}

package com.wayfarer;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Wayfarer implements ModInitializer {
	public static final String MOD_ID = "wayfarer";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Wayfarer initialized!");
	}
}

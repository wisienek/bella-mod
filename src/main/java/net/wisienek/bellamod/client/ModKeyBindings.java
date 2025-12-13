package net.wisienek.bellamod.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public class ModKeyBindings {

	public static final String KEY_CATEGORY = "key.categories.bellamod";

	public static final KeyMapping OPEN_CHARACTER_SCREEN = new KeyMapping("key.bellamod.open_character_screen",
	                                                                      KeyConflictContext.IN_GAME,
	                                                                      InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C,
	                                                                      KEY_CATEGORY);
}
package net.wisienek.bellamod.data.reload;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.parser.AbilityTemplateParser;

import java.util.Map;

import javax.annotation.Nonnull;

public class AbilityTemplateReloadListener extends SimpleJsonResourceReloadListener {

	private static final Gson GSON = new Gson();

	public AbilityTemplateReloadListener() {
		super(GSON, "abilities");
	}

	@Override
	protected void apply(
			@Nonnull Map<ResourceLocation, JsonElement> jsons, @Nonnull ResourceManager resourceManager,
			@Nonnull ProfilerFiller profiler) {
		AbilityTemplateManager manager = AbilityTemplateManager.getInstance();

		manager.clear();

		jsons.forEach((id, json) -> {
			try {
				AbilityTemplate template = AbilityTemplateParser.parse(id, json.getAsJsonObject());
				manager.add(template);
			} catch (Exception e) {
				System.err.println("[BellaMod] Failed to load ability template: " + id);
				e.printStackTrace();
			}
		});
	}
}

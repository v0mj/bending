package com.elementalmod.client.render;

import com.elementalmod.ElementalMod;
import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;

/** Changes the finished world, before the hands are drawn: into a picture of ink, into one that stands still, or into shadow. */
public final class WorldFilter {
	/** What is red stays red, and what is far away gets lost in mist. */
	public static final WorldFilter INK = new WorldFilter("ink");
	/** The colors run out of everything but gold. The warp pulls the view back along its own middle. */
	public static final WorldFilter TIME = new WorldFilter("time");
	/** As somebody sees who is a shadow. */
	public static final WorldFilter SHADOW = new WorldFilter("shadow");

	private final ResourceLocation post;
	@Nullable
	private PostChain chain;
	private boolean failed;
	private int width;
	private int height;

	private WorldFilter(String name) {
		post = ElementalMod.id("shaders/post/" + name + ".json");
	}

	public static void init() {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return ElementalMod.id("world_filter");
			}

			@Override
			public void onResourceManagerReload(ResourceManager manager) {
				INK.close();
				TIME.close();
				SHADOW.close();
			}
		});
	}

	private void close() {
		failed = false;
		if (chain != null) {
			chain.close();
			chain = null;
		}
	}

	/** Whether the graphics card could make sense of it. */
	public boolean works() {
		return chain != null && !failed;
	}

	/** Runs after the world is drawn, and before the hands. */
	public void render(float strength, float partialTick) {
		render(strength, 0.0f, partialTick);
	}

	public void render(float strength, float warp, float partialTick) {
		if (strength <= 0.001f && warp <= 0.001f || failed) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (chain == null) {
			try {
				chain = new PostChain(client.getTextureManager(), client.getResourceManager(), client.getMainRenderTarget(), post);
				width = 0;
			} catch (IOException | JsonSyntaxException problem) {
				ElementalMod.LOGGER.warn("The world has to do without {}", post, problem);
				failed = true;
				return;
			}
		}
		if (width != client.getWindow().getWidth() || height != client.getWindow().getHeight()) {
			width = client.getWindow().getWidth();
			height = client.getWindow().getHeight();
			chain.resize(width, height);
		}
		chain.setUniform("Strength", strength);
		chain.setUniform("Warp", warp);
		RenderSystem.disableBlend();
		RenderSystem.disableDepthTest();
		RenderSystem.resetTextureMatrix();
		chain.process(partialTick);
		client.getMainRenderTarget().bindWrite(false);
		RenderSystem.enableDepthTest();
	}
}

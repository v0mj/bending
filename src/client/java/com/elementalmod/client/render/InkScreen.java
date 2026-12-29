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

/** Turns the view into a picture painted with ink on paper. What is red stays red, and what is far away gets lost in mist. */
public final class InkScreen {
	private static final ResourceLocation POST = ElementalMod.id("shaders/post/ink.json");

	@Nullable
	private static PostChain chain;
	private static boolean failed;
	private static int width;
	private static int height;

	private InkScreen() {
	}

	public static void init() {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return ElementalMod.id("ink_screen");
			}

			@Override
			public void onResourceManagerReload(ResourceManager manager) {
				close();
				failed = false;
			}
		});
	}

	private static void close() {
		if (chain != null) {
			chain.close();
			chain = null;
		}
	}

	/** Whether the graphics card could make sense of it. */
	public static boolean works() {
		return chain != null && !failed;
	}

	/** Runs after the world is drawn, and before the hands. */
	public static void render(float strength, float partialTick) {
		if (strength <= 0.001f || failed) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		if (chain == null) {
			try {
				chain = new PostChain(client.getTextureManager(), client.getResourceManager(), client.getMainRenderTarget(), POST);
				width = 0;
			} catch (IOException | JsonSyntaxException problem) {
				ElementalMod.LOGGER.warn("The Living Painting has to do without its picture", problem);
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
		RenderSystem.disableBlend();
		RenderSystem.disableDepthTest();
		RenderSystem.resetTextureMatrix();
		chain.process(partialTick);
		client.getMainRenderTarget().bindWrite(false);
		RenderSystem.enableDepthTest();
	}
}

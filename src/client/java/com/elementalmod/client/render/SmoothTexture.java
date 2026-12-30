package com.elementalmod.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.io.InputStream;

/** A large picture that stays smooth close by and does not flicker far away. The game itself only knows pixels with hard edges. */
final class SmoothTexture extends SimpleTexture {
	/** Halved so often for the distance. More would mix the rows of the picture. */
	private static final int LEVELS = 3;

	private SmoothTexture(ResourceLocation location) {
		super(location);
	}

	/** Loads it, if that has not happened yet. */
	static void load(ResourceLocation location) {
		TextureManager textures = Minecraft.getInstance().getTextureManager();
		if (!(textures.getTexture(location) instanceof SmoothTexture)) {
			textures.register(location, new SmoothTexture(location));
		}
	}

	static void smooth(ResourceLocation location) {
		Minecraft.getInstance().getTextureManager().getTexture(location).setFilter(true, true);
	}

	@Override
	public void load(ResourceManager resources) throws IOException {
		try (InputStream file = resources.open(location); NativeImage image = NativeImage.read(file)) {
			TextureUtil.prepareImage(getId(), LEVELS, image.getWidth(), image.getHeight());
			image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), true, false);
			bind();
			GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
		}
	}
}

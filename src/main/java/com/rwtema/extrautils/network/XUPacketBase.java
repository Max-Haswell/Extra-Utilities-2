package com.rwtema.extrautils.network;

import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public abstract class XUPacketBase {
	public abstract void writeData(ByteBuf data);

	public abstract void readData(ByteBuf data);

	public abstract byte getID();

	public abstract void handleClientSide(EntityPlayer player);

	public abstract void handleServerSide(EntityPlayer player);

	public FMLProxyPacket toFMLProxyPacket() {
		ByteBuf payLoad = Unpooled.buffer();

		payLoad.writeByte(4);
		payLoad.writeByte(getID());
		writeData(payLoad);

		return new FMLProxyPacket(payLoad.copy(), "EXU");
	}

	public void writeTo(ByteBuf data) {
		ByteBuf payLoad = Unpooled.buffer();

		payLoad.writeByte(getID());
		writeData(payLoad);

		data.writeBytes(payLoad.copy());

		payLoad.release();
	}

	// issue #715: packet length fields come from the network and must never be
	// trusted as buffer sizes; malformed packets take a typed empty-string
	// fallback instead of throwing past the current readable window.
	public static String readString(ByteBuf in) {
		int length = Math.min(in.readUnsignedShort(), in.readableBytes());
		byte[] data = new byte[length];
		in.readBytes(data);

		try {
			return new String(data, StandardCharsets.UTF_8);
		} catch (RuntimeException e) {
			return "";
		}
	}

	// issue #715: a claimed NBT byte count is capped by the bytes that are
	// actually readable; malformed NBT falls back to an empty compound instead
	// of propagating an IOException that the 1.7.10 decoder treats as fatal.
	public static NBTTagCompound readNBT(ByteBuf in) {
		int length = in.readInt();
		if (length <= 0 || length > in.readableBytes())
			return new NBTTagCompound();

		byte[] bytes = new byte[length];
		in.readBytes(bytes);
		try {
			DataInputStream stream = new DataInputStream(new ByteArrayInputStream(bytes));
			return CompressedStreamTools.read(stream);
		} catch (IOException e) {
			return new NBTTagCompound();
		} catch (RuntimeException e) {
			return new NBTTagCompound();
		}
	}

	// issue #715: chat payloads are not guaranteed to be valid UTF-8 or sized
	// for IChatComponent; a malformed component becomes empty chat text.
	public static IChatComponent readChatComponent(ByteBuf in) {
		try {
			return IChatComponent.Serializer.func_150699_a(readString(in));
		} catch (RuntimeException e) {
			return new ChatComponentText("");
		}
	}

	public static void writeString(ByteBuf out, String value) {
		byte[] data = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
		int length = data.length;
		if (length > 0x7fff)
			length = 0x7fff;
		out.writeShort(length);
		out.writeBytes(data, 0, length);
	}

	public static void writeNBT(ByteBuf out, NBTTagCompound value) throws IOException {
		if (value == null) {
			out.writeInt(-1);
			return;
		}

		ByteBuf buf = Unpooled.buffer();
		DataOutputStream stream = new io.netty.buffer.ByteBufOutputStream(buf);
		CompressedStreamTools.write(value, stream);
		byte[] bytes = new byte[buf.readableBytes()];
		buf.readBytes(bytes);

		out.writeInt(bytes.length);
		out.writeBytes(bytes);
		buf.release();
	}

	public static void writeChatComponent(ByteBuf out, IChatComponent value) {
		writeString(out, value == null ? "" : IChatComponent.Serializer.func_150688_b(value));
	}

	public static ByteBuf wrapPacketBuffer(PacketBuffer buffer) {
		return buffer;
	}
}

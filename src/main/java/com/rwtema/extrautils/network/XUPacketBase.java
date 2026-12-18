package com.rwtema.extrautils.network;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import java.io.IOException;
import java.nio.charset.Charset;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.Vec3;
import net.minecraft.util.IChatComponent.Serializer;

public abstract class XUPacketBase {
   public abstract void writeData(ByteBuf var1) throws Exception;

   public void writeVec(ByteBuf data, Vec3 vec3) {
      data.writeFloat((float)vec3.xCoord);
      data.writeFloat((float)vec3.yCoord);
      data.writeFloat((float)vec3.zCoord);
   }

   public void writeChatComponent(ByteBuf data, IChatComponent chatComponent) {
      this.writeString(data, Serializer.func_150696_a(chatComponent));
   }

   public IChatComponent readChatComponent(ByteBuf data) {
      // issue #715: malformed chat JSON must not kill the packet pipeline;
      // fall back to empty chat text instead of propagating the parser error.
      try {
         return Serializer.func_150699_a(this.readString(data));
      } catch (RuntimeException var3) {
         return new ChatComponentText("");
      }
   }

   public abstract void readData(EntityPlayer var1, ByteBuf var2);

   public Vec3 readVec(ByteBuf data) {
      return Vec3.createVectorHelper((double)data.readFloat(), (double)data.readFloat(), (double)data.readFloat());
   }

   public abstract void doStuffServer(ChannelHandlerContext var1);

   @SideOnly(Side.CLIENT)
   public abstract void doStuffClient();

   public abstract boolean isValidSenderSide(Side var1);

   public void writeString(ByteBuf data, String string) {
      byte[] stringData = string.getBytes(Charset.forName("UTF-8"));
      data.writeShort(stringData.length);
      data.writeBytes(stringData);
   }

   public String readString(ByteBuf data) {
      // issue #715: the length prefix is attacker-controlled; cap the read to
      // the bytes that are actually readable instead of trusting it.
      int length = Math.min(data.readUnsignedShort(), data.readableBytes());
      byte[] bytes = new byte[length];
      data.readBytes(bytes);
      return new String(bytes, Charset.forName("UTF-8"));
   }

   public void writeNBT(ByteBuf data, NBTTagCompound tag) {
      if(tag == null) {
         data.writeShort(-1);
      } else {
         try {
            byte[] compressed = CompressedStreamTools.compress(tag);
            data.writeShort(compressed.length);
            data.writeBytes(compressed);
         } catch (IOException var4) {
            var4.printStackTrace();
         }

      }

   }

   public NBTTagCompound readNBT(ByteBuf data) {
      int length = data.readShort();
      if(length <= 0) {
         return null;
      }

      // issue #715: a malformed oversized length must take the same null path
      // as a missing tag instead of reading past the buffer.
      if(length > data.readableBytes()) {
         return null;
      }

      byte[] bytes = new byte[length];
      data.readBytes(bytes);

      try {
         return CompressedStreamTools.func_152457_a(bytes, NBTSizeTracker.field_152451_a);
      } catch (IOException var5) {
         var5.printStackTrace();
         return null;
      }
   }

   public void writeItemStack(ByteBuf data, ItemStack item) {
      if(item == null) {
         data.writeShort(-1);
      } else {
         data.writeShort(Item.getIdFromItem(item.getItem()));
         data.writeByte(item.stackSize);
         data.writeShort(item.getItemDamage());
         NBTTagCompound nbttagcompound = null;
         if(item.getItem().isDamageable() || item.getItem().getShareTag()) {
            nbttagcompound = item.stackTagCompound;
         }

         this.writeNBT(data, nbttagcompound);
      }

   }

   public ItemStack readItemStack(ByteBuf data) {
      ItemStack itemstack = null;
      short id = data.readShort();
      if(id >= 0) {
         byte stackSize = data.readByte();
         short metadata = data.readShort();
         itemstack = new ItemStack(Item.getItemById(id), stackSize, metadata);
         itemstack.stackTagCompound = this.readNBT(data);
      }

      return itemstack;
   }
}

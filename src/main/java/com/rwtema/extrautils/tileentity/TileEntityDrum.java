package com.rwtema.extrautils.tileentity;

import com.rwtema.extrautils.texture.LiquidColorRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

public class TileEntityDrum extends TileEntity implements IFluidHandler {
   public static final int numBuckets = 256;
   public static final int defaultCapacity = 256000;
   private FluidTank tank = new FluidTank(256000);
   public static int numTicksTilDisplayEmpty = 100;
   public boolean recentlyDrained = false;
   public boolean recentlyFilled = false;
   public FluidStack prevFluid = null;
   boolean sided = false;

   public TileEntityDrum() {
   }

   public TileEntityDrum(int metadata) {
      this.blockMetadata = metadata;
      this.setCapacityFromMetadata(metadata);
   }

   public static int getCapacityFromMetadata(int meta) {
      return meta == 1?65536000:256000;
   }

   public void setCapacityFromMetadata(int meta) {
      if(meta == 1) {
         this.tank.setCapacity(getCapacityFromMetadata(meta));
      }

   }

   public void loadDrumFromNBT(NBTTagCompound par1NBTTagCompound) {
      this.tank.setFluid((FluidStack)null);
      this.tank.readFromNBT(par1NBTTagCompound.getCompoundTag("tank"));
   }

   public void writeDrumToNBT(NBTTagCompound par1NBTTagCompound) {
      NBTTagCompound tag = new NBTTagCompound();
      this.tank.writeToNBT(tag);
      par1NBTTagCompound.setTag("tank", tag);
   }

   public void readFromNBT(NBTTagCompound tag) {
      super.readFromNBT(tag);
      this.loadDrumFromNBT(tag);
      this.tank.setCapacity(tag.getCompoundTag("tank").getInteger("capacity"));
      if(this.tank.getFluid() != null) {
         this.prevFluid = this.tank.getFluid().copy();
      }

   }

   public void writeToNBT(NBTTagCompound tag) {
      super.writeToNBT(tag);
      this.writeDrumToNBT(tag);
      NBTTagCompound tag2 = tag.getCompoundTag("tank");
      tag2.setInteger("capacity", this.tank.getCapacity());
      tag.setTag("tank", tag2);
   }

   public boolean canUpdate() {
      return false;
   }

   public Packet getDescriptionPacket() {
      NBTTagCompound t = new NBTTagCompound();
      this.writeDrumToNBT(t);
      return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 4, t);
   }

   @SideOnly(Side.CLIENT)
   public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
      if(this.worldObj.isRemote) {
         this.loadDrumFromNBT(pkt.func_148857_g());
         this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
      }
   }

   public void ticked() {
      if(this.recentlyDrained) {
         this.recentlyDrained = false;
         if(this.recentlyFilled) {
            this.recentlyFilled = false;
            this.worldObj.scheduleBlockUpdate(this.xCoord, this.yCoord, this.zCoord, this.getBlockType(), numTicksTilDisplayEmpty);
         } else {
            this.prevFluid = null;
            this.markDirty();
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
         }
      }

   }

   public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
      if(this.sided && from.ordinal() > 1) {
         return 0;
      } else {
         boolean t2 = this.tank.getFluid() == null;
         int t = this.tank.fill(resource, doFill);
         if(doFill) {
            if(t2 && this.tank.getFluid() != null && !this.tank.getFluid().isFluidEqual(this.prevFluid)) {
               this.prevFluid = this.tank.getFluid().copy();
               this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
            }

            if(t != 0) {
               this.recentlyFilled = true;
               this.markDirty();
               // issue #411: sync partial fills immediately; the client tank only
               // updates through the description packet.
               this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
            }
         }

         return t;
      }
   }

   public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
      if((!this.sided || from.ordinal() <= 1) && resource != null && resource.isFluidEqual(this.tank.getFluid())) {
         if(doDrain) {
            this.markDirty();
         }

         return this.drain(from, resource.amount, doDrain);
      } else {
         return null;
      }
   }

   public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
      if((!this.sided || from.ordinal() <= 1) && this.tank.getFluidAmount() > 0) {
         FluidStack t = this.tank.drain(maxDrain, doDrain);
         if(doDrain && t != null) {
            if(this.tank.getFluidAmount() == 0) {
               this.recentlyFilled = false;
               this.recentlyDrained = true;
               this.worldObj.scheduleBlockUpdate(this.xCoord, this.yCoord, this.zCoord, this.getBlockType(), numTicksTilDisplayEmpty);
            }

            this.markDirty();
            // issue #411: sync every real drain; partial drains previously had no
            // markBlockForUpdate and left the client display stale.
            if(t.getFluidAmount() > 0) {
               this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
            }
         }

         return t;
      } else {
         return null;
      }
   }

   public boolean canFill(ForgeDirection from, Fluid fluid) {
      return !this.sided || from.ordinal() <= 1;
   }

   public boolean canDrain(ForgeDirection from, Fluid fluid) {
      return true;
   }

   public FluidTankInfo[] getTankInfo(ForgeDirection from) {
      return new FluidTankInfo[]{this.tank.getInfo()};
   }

   @SideOnly(Side.CLIENT)
   public int getColor() {
      return LiquidColorRegistry.getFluidColor(this.tank.getFluid());
   }
}

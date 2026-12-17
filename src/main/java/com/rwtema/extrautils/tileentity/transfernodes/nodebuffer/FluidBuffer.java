package com.rwtema.extrautils.tileentity.transfernodes.nodebuffer;

import com.rwtema.extrautils.tileentity.transfernodes.pipes.IPipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.IFluidHandler;

public class FluidBuffer implements INodeBuffer
{
    public INode node;
    public FluidTank tank = new FluidTank(8000);

    @Override
    public boolean transfer(TileEntity tile, ForgeDirection side, IPipe insertingPipe, int x, int y, int z, ForgeDirection travelDir)
    {
        if (this.isEmpty())
            return true;

        if (tile instanceof IFluidHandler)
        {
            IFluidHandler destTank = (IFluidHandler) tile;
            int filter = -1;
            boolean eof = false;
            boolean fullDeposit = false;
            if (insertingPipe != null)
            {
                filter = insertingPipe.limitTransfer(tile, side, this);
                eof = insertingPipe.getOutputDirections(tile.getWorldObj(), x, y, z, travelDir, this).isEmpty();
                String pipeType = insertingPipe.getPipeType();
                fullDeposit = "Sorting".equals(pipeType) || "ModSorting".equals(pipeType);
            }

            if (filter < 0)
                filter = this.tank.getFluidAmount();

            // Sorting pipes promise that a transfer node deposits its full buffer
            // when the destination can accept it. Other branching pipes retain
            // the legacy half-buffer split so they can serve another output.
            if (!eof && !fullDeposit && filter > 1)
                filter /= 2;

            FluidStack fluid = this.tank.getFluid();
            if (fluid != null && filter > 0)
            {
                FluidStack offered = fluid.copy();
                offered.amount = Math.min(offered.amount, filter);
                int accepted = destTank.fill(side, offered, false);
                if (accepted > 0)
                {
                    FluidStack drained = this.tank.drain(accepted, true);
                    if (drained != null && drained.amount > 0)
                        destTank.fill(side, drained, true);
                }
            }
        }

        return true;
    }

    @Override
    public Object getBuffer()
    {
        return this.tank;
    }

    @Override
    public String getBufferType()
    {
        return "fluid";
    }

    @Override
    public void setBuffer(Object buffer)
    {
        if (buffer instanceof FluidTank)
            this.tank = (FluidTank) buffer;
    }

    @Override
    public boolean isEmpty()
    {
        if (this.tank.getFluid() != null)
        {
            if (this.tank.getFluid().amount == 0)
            {
                this.tank.setFluid(null);
                return true;
            }
            return false;
        }
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound tags)
    {
        if (tags.hasKey("buffer"))
            this.tank.readFromNBT(tags.getCompoundTag("buffer"));
        else
            this.tank = new FluidTank(6400);
    }

    @Override
    public void writeToNBT(NBTTagCompound tags)
    {
        if (this.tank != null)
        {
            NBTTagCompound tankTag = new NBTTagCompound();
            this.tank.writeToNBT(tankTag);
            tags.setTag("buffer", tankTag);
        }
    }

    @Override
    public void setNode(INode node)
    {
        this.node = node;
    }

    @Override
    public INode getNode()
    {
        return this.node;
    }

    @Override
    public boolean transferTo(INodeBuffer receptor, int no)
    {
        if (this.getBuffer() == null || !this.getBufferType().equals(receptor.getBufferType()))
            return false;
        if (!(receptor.getNode() instanceof IFluidHandler))
            return false;

        ForgeDirection dir = receptor.getNode().getNodeDir();
        IFluidHandler dest = (IFluidHandler) receptor.getNode();
        int amount = dest.fill(dir, this.tank.drain(200 * no, false), false);
        if (amount <= 0)
            return false;

        dest.fill(dir, this.tank.drain(amount, true), true);
        receptor.setBuffer(dest);
        receptor.markDirty();
        return true;
    }

    @Override
    public synchronized Object recieve(Object value)
    {
        if (!(value instanceof FluidStack))
            return value;

        FluidStack fluid = (FluidStack) value;
        fluid.amount -= this.tank.fill(fluid, true);
        return fluid;
    }

    @Override
    public void markDirty()
    {
        this.node.bufferChanged();
    }

    @Override
    public boolean shouldSearch()
    {
        return !this.isEmpty();
    }
}

package com.rwtema.extrautils.tileentity.transfernodes.nodebuffer;

import com.rwtema.extrautils.tileentity.transfernodes.TileEntityRetrievalNodeLiquid;
import com.rwtema.extrautils.tileentity.transfernodes.pipes.IPipe;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

public class FluidBufferRetrieval extends FluidBuffer
{
    @Override
    public boolean shouldSearch()
    {
        return this.tank.getFluidAmount() < this.tank.getCapacity();
    }

    @Override
    public boolean transfer(TileEntity tile, ForgeDirection side, IPipe insertingPipe, int x, int y, int z, ForgeDirection travelDir)
    {
        if (!(tile instanceof IFluidHandler) || this.node == null || !(this.node.getNode() instanceof TileEntityRetrievalNodeLiquid))
            return true;

        TileEntityRetrievalNodeLiquid retrievalNode = (TileEntityRetrievalNodeLiquid) this.node.getNode();
        int remaining = this.tank.getCapacity() - this.tank.getFluidAmount();
        if (remaining <= 0)
            return true;

        int limit = retrievalNode.upgradeNo(3) == 0 ? 200 : this.tank.getCapacity();
        int request = Math.min(limit, remaining);
        if (request <= 0)
            return true;

        IFluidHandler source = (IFluidHandler) tile;
        FluidStack simulated = source.drain(side, request, false);
        int accepted = retrievalNode.fill(retrievalNode.getNodeDir(), simulated, false);
        if (accepted <= 0)
            return true;

        FluidStack drained = source.drain(side, accepted, true);
        if (drained == null || drained.amount <= 0)
            return true;

        int filled = retrievalNode.fill(retrievalNode.getNodeDir(), drained, true);
        return filled <= 0;
    }
}

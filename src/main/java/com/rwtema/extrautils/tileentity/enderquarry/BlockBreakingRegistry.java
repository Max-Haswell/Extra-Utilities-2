package com.rwtema.extrautils.tileentity.enderquarry;

import com.rwtema.extrautils.LogHelper;
import com.rwtema.extrautils.tileentity.enderquarry.BlockDummy;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockLiquid;
import net.minecraft.init.Blocks;
import net.minecraft.launchwrapper.LaunchClassLoader;
import net.minecraftforge.fluids.IFluidBlock;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public class BlockBreakingRegistry {
   public static BlockBreakingRegistry instance = new BlockBreakingRegistry();
   public static HashMap<Block, BlockBreakingRegistry.entry> entries = new HashMap();
   public static Set<String> methodNames = null;
   public static Map<String, Boolean> names = new HashMap();
   public static LaunchClassLoader cl = (LaunchClassLoader)BlockBreakingRegistry.class.getClassLoader();

   private static entry getEntry(Block id) {
      return id == null ? null : entries.get(id);
   }

   public static boolean blackList(Block id) {
      entry value = getEntry(id);
      // Blocks registered after the quarry scan must not crash the world.
      // They are treated as ordinary blocks until the next registry setup.
      return value != null && value.blackList;
   }

   public static boolean isSpecial(Block id) {
      entry value = getEntry(id);
      return value != null && value.isSpecial;
   }

   public static boolean isFence(Block id) {
      entry value = getEntry(id);
      return value != null && value.isFence;
   }

   public static boolean isFluid(Block id) {
      entry value = getEntry(id);
      return value != null && value.isFluid;
   }

   public void setupBreaking() {
      if(methodNames == null) {
         methodNames = new HashSet();

         for(Method m : BlockDummy.class.getDeclaredMethods()) {
            methodNames.add(m.getName());
         }

         for(Object aBlockRegistry : Block.blockRegistry) {
            entries.put((Block)aBlockRegistry, new BlockBreakingRegistry.entry());
         }

         ((BlockBreakingRegistry.entry)entries.get(Blocks.torch)).blackList = true;

         for(Object aBlockRegistry : Block.blockRegistry) {
            Block block = (Block)aBlockRegistry;
            BlockBreakingRegistry.entry e = (BlockBreakingRegistry.entry)entries.get(block);
            String name = block.getClass().getName();
            if(block.getUnlocalizedName() != null) {
               name = block.getUnlocalizedName();
            }

            try {
               name = Block.blockRegistry.getNameForObject(block);
            } catch (Exception var10) {
               LogHelper.error("Error getting name for block " + name, new Object[0]);
               var10.printStackTrace();
            }

            e.isFence = false;

            try {
               e.isFence = block.getRenderType() == 11;
            } catch (Exception var7) {
               LogHelper.error("Error checking block class code: Exception calling getRenderType() on block " + name, new Object[0]);
               var7.printStackTrace();
            } catch (NoClassDefFoundError var8) {
               throw new RuntimeException("Serious error calling getRenderType() on block " + name + " : Likely cause is client-side code is being called server-side", var8);
            } catch (Throwable var9) {
               throw new RuntimeException("Serious error calling getRenderType() on block " + name, var9);
            }

            e.isFence = e.isFence || block instanceof BlockFence;
            if(block instanceof BlockLiquid || block instanceof IFluidBlock) {
               e.blackList = true;
               e.isFluid = true;
            }

            e.isSpecial = this.hasSpecialBreaking(block.getClass());
         }

      }
   }

   public boolean hasSpecialBreaking(Class clazz) {
      if(clazz != null && !clazz.equals(Block.class)) {
         if(names.containsKey(clazz.getName())) {
            return ((Boolean)names.get(clazz.getName())).booleanValue();
         } else {
            LogHelper.fine("Checking class for special block breaking code: " + clazz.getName(), new Object[0]);

            try {
               byte[] bytes;
               if(clazz.getClassLoader() instanceof LaunchClassLoader) {
                  bytes = ((LaunchClassLoader)clazz.getClassLoader()).getClassBytes(clazz.getName());
               } else {
                  bytes = cl.getClassBytes(clazz.getName());
               }

               ClassNode classNode = new ClassNode();
               ClassReader classReader = new ClassReader(bytes);
               classReader.accept(classNode, 0);

               for(MethodNode method : classNode.methods) {
                  if(methodNames.contains(method.name)) {
                     LogHelper.fine("Detected special block breaking code in class: " + clazz.getName(), new Object[0]);
                     names.put(clazz.getName(), Boolean.valueOf(true));
                     return true;
                  }
               }
            } catch (Throwable var8) {
               try {
                  for(Method m : clazz.getDeclaredMethods()) {
                     if(methodNames.contains(m.getName())) {
                        LogHelper.fine("Detected special block breaking code in class: " + clazz.getName(), new Object[0]);
                        names.put(clazz.getName(), Boolean.valueOf(true));
                        return true;
                     }
                  }
               } catch (Throwable var7) {
                  LogHelper.error("Error checking block class code: " + clazz.getName(), new Object[0]);
                  var8.printStackTrace();
                  var7.printStackTrace();
                  names.put(clazz.getName(), Boolean.valueOf(true));
                  return true;
               }
            }

            boolean result = this.hasSpecialBreaking(clazz.getSuperclass());
            names.put(clazz.getName(), Boolean.valueOf(result));
            return result;
         }
      } else {
         return false;
      }
   }

   public static class entry {
      public boolean isSpecial = false;
      public boolean blackList = false;
      public boolean isFence = false;
      public boolean isFluid = false;
   }
}

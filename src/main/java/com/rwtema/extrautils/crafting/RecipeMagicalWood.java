package com.rwtema.extrautils.crafting;

import com.rwtema.extrautils.ExtraUtils;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

public class RecipeMagicalWood extends ShapedRecipes {
   public static final ItemStack gold = new ItemStack(Items.gold_ingot);
   public static final ItemStack bookshelf = new ItemStack(Blocks.bookshelf);
   public static final ItemStack book = new ItemStack(Items.enchanted_book);

   public RecipeMagicalWood() {
      super(3, 3, new ItemStack[]{gold, book, gold, book, bookshelf, book, gold, book, gold}, new ItemStack(ExtraUtils.decorative1, 1, 8));
   }

   public int getEnchantmentLevel(ItemStack book) {
      NBTTagList nbttaglist = book.getItem() == Items.enchanted_book?Items.enchanted_book.func_92110_g(book):book.getEnchantmentTagList();
      int m = 0;
      if(nbttaglist != null) {
         if(nbttaglist.tagCount() == 0) {
            return 0;
         }

         int j = book.getItem().getItemEnchantability();
         j = j / 2;
         j = 1 + 2 * (j >> 1);
         if(j < 1) {
            j = 1;
         }

         for(int i = 0; i < nbttaglist.tagCount(); ++i) {
         short short1 = nbttaglist.getCompoundTagAt(i).getShort("id");
         short short2 = nbttaglist.getCompoundTagAt(i).getShort("lvl");
         // issue #475: book NBT can reference unregistered or out-of-range
         // enchantment ids; skip those entries instead of dereferencing null.
         if(short1 < 0 || short1 >= Enchantment.enchantmentsList.length || Enchantment.enchantmentsList[short1] == null) {
            continue;
         }
         float k = (float)Enchantment.enchantmentsList[short1].getMinEnchantability(short2);
            k = k - 0.5F;
            k = k * 0.869F;
            k = k - (float)j;
            if(k < 1.0F) {
               k = 1.0F;
            }

            m = Math.max(m, (int)Math.floor((double)k));
         }
      }

      return m;
   }

   public boolean matches(InventoryCrafting par1InventoryCrafting, World par2World) {
      return this.checkMatch(par1InventoryCrafting) > 0;
   }

   private int checkMatch(InventoryCrafting par1InventoryCrafting) {
      int n = 0;

      for(int k = 0; k < 3; ++k) {
         for(int l = 0; l < 3; ++l) {
            ItemStack itemstack = this.recipeItems[k + l * this.recipeWidth];
            ItemStack itemstack1 = par1InventoryCrafting.getStackInRowAndColumn(k, l);
            if(itemstack1 == null) {
               return 0;
            }

            if(itemstack.getItem() == book.getItem()) {
               int m = this.getEnchantmentLevel(itemstack1);
               if(m == 0) {
                  return 0;
               }

               n += m;
            } else {
               if(itemstack.getItem() != itemstack1.getItem()) {
                  return 0;
               }

               if(itemstack.getItemDamage() != 32767 && itemstack.getItemDamage() != itemstack1.getItemDamage()) {
                  return 0;
               }
            }
         }
      }

      n = n / 8;
      if(n < 1) {
         n = 1;
      }

      if(n > 64) {
         return 64;
      } else {
         return n;
      }
   }

   public ItemStack getCraftingResult(InventoryCrafting par1InventoryCrafting) {
      ItemStack itemstack = this.getRecipeOutput().copy();
      itemstack.stackSize = this.checkMatch(par1InventoryCrafting);
      return itemstack;
   }
}

package com.astryxion.inventoryrestore;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod(InventoryRestore.MODID)
public class InventoryRestore {
    public static final String MODID = "inventoryrestore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public InventoryRestore() {
        MinecraftForge.EVENT_BUS.register(new DeathRestoreHandler());
    }
}

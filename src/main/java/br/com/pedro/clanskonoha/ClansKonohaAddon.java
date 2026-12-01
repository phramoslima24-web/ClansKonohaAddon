package br.com.pedro.clanskonoha;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;

@Mod(ClansKonohaAddon.MODID)
public class ClansKonohaAddon {
    public static final String MODID = "clanskonoha";
    public ClansKonohaAddon() { MinecraftForge.EVENT_BUS.register(new ClanSystems()); }
}

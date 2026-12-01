
package br.com.pedro.clanskonoha;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Random;

public class ClanSystems {
    private static final String NPC_TAG = "clanskonoha_clan";
    private static final String MISSION = "clanskonoha_mission";
    private static final String GOAL = "clanskonoha_goal";
    private static final String COUNT = "clanskonoha_count";
    private static final String[] CLANS = {"uchiha", "uzumaki", "nara", "hyuga"};
    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public void commands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();

        d.register(Commands.literal("missao")
                .executes(c -> mission(c.getSource())));

        d.register(Commands.literal("missão")
                .executes(c -> mission(c.getSource())));

        d.register(Commands.literal("clanskonoha")
                .then(Commands.literal("gerar")
                        .executes(c -> generate(c.getSource())))
                .then(Commands.literal("status")
                        .executes(c -> status(c.getSource())))
                .then(Commands.literal("ajuda")
                        .executes(c -> help(c.getSource()))));
    }

    private int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
                "/clanskonoha gerar — constrói os quatro distritos ao redor da sua posição. "
                + "/missão — recebe uma missão do seu clã. "
                + "/clanskonoha status — vê o progresso."
        ).withStyle(ChatFormatting.YELLOW), false);

        return 1;
    }

    private int mission(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer p)) return 0;

        String clan = playerClan(p);

        if (clan == null) {
            p.sendSystemMessage(Component.literal(
                    "Você ainda não possui um clã reconhecido. Escolha um dos clãs no Narutoto primeiro."
            ).withStyle(ChatFormatting.RED));
            return 0;
        }

        if (p.getPersistentData().getInt(GOAL) > 0) {
            p.sendSystemMessage(Component.literal(
                    "Você já tem uma missão ativa. Use /clanskonoha status para ver o progresso."
            ).withStyle(ChatFormatting.YELLOW));
            return 1;
        }

        int goal = 25 + RANDOM.nextInt(16);

        p.getPersistentData().putString(MISSION, clan);
        p.getPersistentData().putInt(GOAL, goal);
        p.getPersistentData().putInt(COUNT, 0);

        p.sendSystemMessage(Component.literal(
                "✦ NOVA MISSÃO: ASSASSINAR SEU CLÃ ✦"
        ).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));

        p.sendSystemMessage(Component.literal(
                "Alvo: eliminar " + goal + " membros do clã " + title(clan) + "."
        ).withStyle(ChatFormatting.RED));

        p.sendSystemMessage(Component.literal(
                "Progresso: 0/" + goal + ". A missão só conta os NPCs gerados por este addon."
        ).withStyle(ChatFormatting.GRAY));

        return 1;
    }

    private int status(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer p)) return 0;

        int goal = p.getPersistentData().getInt(GOAL);

        if (goal <= 0) {
            p.sendSystemMessage(Component.literal(
                    "Você não tem missão ativa. Digite /missão."
            ).withStyle(ChatFormatting.GRAY));
            return 1;
        }

        int count = p.getPersistentData().getInt(COUNT);

        p.sendSystemMessage(Component.literal(
                "Missão: eliminar membros " +
                title(p.getPersistentData().getString(MISSION)) +
                " — " + count + "/" + goal
        ).withStyle(ChatFormatting.GOLD));

        return 1;
    }

    private int generate(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer p)) return 0;

        ServerLevel level = p.serverLevel();
        BlockPos origin = p.blockPosition();

        AABB area = new AABB(origin).inflate(150);

        boolean already = !level.getEntitiesOfClass(
                Entity.class,
                area,
                e -> e.getPersistentData().getBoolean("clanskonoha_generated")
        ).isEmpty();

        if (already) {
            p.sendSystemMessage(Component.literal(
                    "Já encontrei distritos deste addon por perto. Não vou duplicar os bairros."
            ).withStyle(ChatFormatting.RED));
            return 0;
        }

        p.sendSystemMessage(Component.literal(
                "Construindo os quatro bairros de Konoha... isso pode levar alguns segundos."
        ).withStyle(ChatFormatting.YELLOW));

        buildRoad(level, origin);

        int[][] offsets = {
                {-64, -64},
                {64, -64},
                {-64, 64},
                {64, 64}
        };

        for (int i = 0; i < CLANS.length; i++) {
            String clan = CLANS[i];

            BlockPos center = origin.offset(
                    offsets[i][0], 0, offsets[i][1]
            );

            buildDistrict(level, center, clan);
            spawnClan(level, center, clan, 32);
        }

        p.sendSystemMessage(Component.literal(
                "Konoha foi ampliada! 4 distritos e 128 membros foram criados. "
                + "Os bairros ficam em quatro direções opostas."
        ).withStyle(ChatFormatting.GREEN));

        p.sendSystemMessage(Component.literal(
                "Importante: execute este comando em uma área livre, no centro de Konoha. "
                + "Faça backup do mundo antes."
        ).withStyle(ChatFormatting.GRAY));

        return 1;
    }

    private void buildRoad(ServerLevel level, BlockPos o) {
        for (int n = -68; n <= 68; n++) {
            for (int w = -2; w <= 2; w++) {
                place(level, o.offset(n, 0, w), Blocks.COBBLESTONE);
                place(level, o.offset(w, 0, n), Blocks.COBBLESTONE);
            }
        }

        place(level, o, Blocks.LANTERN);
    }

    private void buildDistrict(ServerLevel level, BlockPos c, String clan) {
        BlockState road = Blocks.COBBLESTONE.defaultBlockState();

        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                if (Math.abs(x) == 15 || Math.abs(z) == 15) {
                    place(level, c.offset(x, 0, z), Blocks.OAK_FENCE);
                }
            }
        }

        for (int x = -2; x <= 2; x++) {
            for (int z = -15; z <= 15; z++) {
                place(level, c.offset(x, 0, z), road);
            }
        }

        for (int i = 0; i < 5; i++) {
            int x = (i % 2 == 0 ? -9 : 9);
            int z = -10 + i * 5;

            house(level, c.offset(x, 0, z), clan, i);
        }

        place(level, c, Blocks.BELL);
        place(level, c.offset(0, 1, 0), Blocks.AIR);

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                place(level, c.offset(x, -1, z), Blocks.STONE_BRICKS);
            }
        }
    }

    private void house(ServerLevel level, BlockPos p, String clan, int variant) {
        var wall = clan.equals("uchiha")
                ? Blocks.RED_TERRACOTTA
                : clan.equals("uzumaki")
                ? Blocks.ORANGE_TERRACOTTA
                : clan.equals("nara")
                ? Blocks.SPRUCE_PLANKS
                : Blocks.WHITE_TERRACOTTA;

        var roof = clan.equals("uchiha")
                ? Blocks.DARK_OAK_PLANKS
                : clan.equals("uzumaki")
                ? Blocks.RED_NETHER_BRICKS
                : clan.equals("nara")
                ? Blocks.SPRUCE_PLANKS
                : Blocks.QUARTZ_BLOCK;

        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                place(level, p.offset(x, 0, z), Blocks.OAK_PLANKS);

                for (int y = 1; y <= 4; y++) {
                    if (x == 0 || x == 6 || z == 0 || z == 6) {
                        place(level, p.offset(x, y, z), wall);
                    }
                }

                place(level, p.offset(x, 5, z), roof);
            }
        }

        place(level, p.offset(3, 1, 0), Blocks.AIR);
        place(level, p.offset(3, 2, 0), Blocks.AIR);
        place(level, p.offset(1, 2, 1), Blocks.GLASS);
        place(level, p.offset(5, 2, 1), Blocks.GLASS);
        place(level, p.offset(3, 1, 3), Blocks.LANTERN);
    }

    private void place(
            ServerLevel level,
            BlockPos pos,
            net.minecraft.world.level.block.Block block
    ) {
        place(level, pos, block.defaultBlockState());
    }

    private void place(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.isInWorldBounds(pos)) {
            level.setBlock(pos, state, 3);
        }
    }

    private void spawnClan(
            ServerLevel level,
            BlockPos center,
            String clan,
            int amount
    ) {
        for (int i = 0; i < amount; i++) {
            Entity entity = createClanNpc(level, clan, i);

            if (entity == null) continue;

            double x = center.getX() + RANDOM.nextInt(25) - 12;
            double z = center.getZ() + RANDOM.nextInt(25) - 12;

            BlockPos spawn = level.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos((int) x, center.getY(), (int) z)
            );

            entity.moveTo(
                    spawn.getX() + 0.5,
                    spawn.getY(),
                    spawn.getZ() + 0.5,
                    RANDOM.nextFloat() * 360,
                    0
            );

            entity.getPersistentData().putString(NPC_TAG, clan);
            entity.getPersistentData().putBoolean("clanskonoha_generated", true);
            entity.setCustomName(Component.literal(
                    title(clan) + " " + String.format("%02d", i + 1)
            ));
            entity.setCustomNameVisible(false);

            // CORREÇÃO: setPersistenceRequired pertence a Mob, não a Entity.
            if (entity instanceof Mob mob) {
                mob.setPersistenceRequired();
                mob.setCanPickUpLoot(false);

                var health = mob.getAttribute(Attributes.MAX_HEALTH);
                if (health != null) health.setBaseValue(40.0);

                var damage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
                if (damage != null) damage.setBaseValue(6.0);

                var speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) {
                    speed.setBaseValue(Math.max(0.28, speed.getBaseValue()));
                }

                mob.setHealth(mob.getMaxHealth());

                mob.targetSelector.addGoal(
                        1,
                        new NearestAttackableTargetGoal<>(mob, Player.class, true)
                );

                if (mob instanceof PathfinderMob pathfinder
                        && entity instanceof Villager) {
                    pathfinder.goalSelector.addGoal(
                            1,
                            new MeleeAttackGoal(pathfinder, 1.15, true)
                    );
                }
            }

            level.addFreshEntity(entity);
        }
    }

    private Entity createClanNpc(ServerLevel level, String clan, int i) {
        String[] ids = switch (clan) {
            case "uchiha" -> new String[]{
                    "narutoto:uchiha_npc_1",
                    "narutoto:uchiha_npc_2",
                    "narutoto:uchiha_npc_3"
            };
            case "hyuga" -> new String[]{
                    "narutoto:hyuga_npc"
            };
            default -> new String[0];
        };

        if (ids.length > 0) {
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(
                    new ResourceLocation(ids[i % ids.length])
            );

            if (type != null) {
                return type.create(level);
            }
        }

        // Nara e Uzumaki usam aldeões identificados pelo addon.
        Villager villager = EntityType.VILLAGER.create(level);

        if (villager != null) {
            villager.setVillagerData(
                    villager.getVillagerData().setProfession(
                            clan.equals("nara")
                                    ? VillagerProfession.CARTOGRAPHER
                                    : VillagerProfession.CLERIC
                    )
            );

            villager.setVillagerXp(10);
        }

        return villager;
    }

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) {
            return;
        }

        String clan = event.getEntity().getPersistentData().getString(NPC_TAG);

        if (clan.isBlank()) return;

        var data = killer.getPersistentData();

        if (!clan.equals(data.getString(MISSION)) || data.getInt(GOAL) <= 0) {
            return;
        }

        int count = data.getInt(COUNT) + 1;
        data.putInt(COUNT, count);

        int goal = data.getInt(GOAL);

        if (count >= goal) {
            data.putInt(GOAL, 0);
            data.putInt(COUNT, 0);
            data.putString(MISSION, "");

            killer.sendSystemMessage(Component.literal(
                    "MISSÃO CONCLUÍDA! Você eliminou " + goal + " membros do clã."
            ).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));

            killer.giveExperiencePoints(250);

        } else if (count % 5 == 0 || count == goal) {
            killer.sendSystemMessage(Component.literal(
                    "Progresso da missão: " + count + "/" + goal
            ).withStyle(ChatFormatting.GOLD));
        }
    }

    private String playerClan(ServerPlayer p) {
        for (String clan : CLANS) {
            Advancement a = p.getServer().getAdvancements().getAdvancement(
                    new ResourceLocation("narutoto", clan + "_clan")
            );

            if (a != null && p.getAdvancements().getOrStartProgress(a).isDone()) {
                return clan;
            }
        }

        return null;
    }

    private String title(String clan) {
        return clan.isEmpty()
                ? "Desconhecido"
                : Character.toUpperCase(clan.charAt(0)) + clan.substring(1);
    }
}
